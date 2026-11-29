package kz.agromarket.orders.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.cart.persistence.CartEntity;
import kz.agromarket.cart.persistence.CartRepository;
import kz.agromarket.catalog.persistence.ProductEntity;
import kz.agromarket.common.DomainException;
import kz.agromarket.common.EventBus;
import kz.agromarket.common.Money;
import kz.agromarket.delivery.DeliveryCostStrategy;
import kz.agromarket.delivery.DeliveryStrategyFactory;
import kz.agromarket.orders.Order;
import kz.agromarket.orders.OrderCheck;
import kz.agromarket.orders.OrderDraft;
import kz.agromarket.orders.persistence.OrderEntity;
import kz.agromarket.orders.persistence.OrderItemEntity;
import kz.agromarket.orders.persistence.OrderRepository;
import kz.agromarket.orders.persistence.SubOrderEntity;
import kz.agromarket.orders.web.OrderDtos.CheckoutRequest;
import kz.agromarket.orders.web.OrderDtos.OrderPreview;
import kz.agromarket.orders.web.OrderDtos.OrderResponse;
import kz.agromarket.orders.web.OrderDtos.PreviewLine;
import kz.agromarket.payments.PaymentGateway;
import kz.agromarket.payments.PaymentGatewayFactory;
import kz.agromarket.payments.persistence.PaymentEntity;
import kz.agromarket.payments.persistence.PaymentRepository;
import kz.agromarket.pricing.PriceQuote;
import kz.agromarket.pricing.PricingService;
import kz.agromarket.pricing.PromoCode;
import kz.agromarket.pricing.persistence.PromoCodeEntity;
import kz.agromarket.pricing.persistence.PromoCodeRepository;
import kz.agromarket.reviews.persistence.ReviewEntity;
import kz.agromarket.reviews.persistence.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-08, US-09, US-10. Тапсырысты рәсімдеу және төлеу — жобаның басты сценарийі.
 *
 * Бір сұраныста 6 паттерн бірге жұмыс істейді:
 *   1. Chain of Responsibility — OrderCheck: қалдық → салмақ → өңір → алаяқтық
 *   2. Decorator              — PricingService: базалық баға → көтерме → маусымдық → промокод
 *   3. Factory Method         — DeliveryStrategyFactory, PaymentGatewayFactory
 *   4. Strategy               — DeliveryCostStrategy: жеткізу құны тәсілге байланысты
 *   5. Adapter                — PaymentGateway: Stripe / қолма-қол бірдей интерфейспен
 *   6. Observer               — EventBus: «төленді» оқиғасы, тыңдаушылар өздері әрекет етеді
 *
 * Бұл сервис нақты кластарды (StripeAdapter, IntercityStrategy, ...) білмейді —
 * тек интерфейстермен жұмыс істейді. Жаңа тәсіл қосу үшін бұл файл өзгермейді.
 */
@Service
@Transactional
public class CheckoutService {

    private final CartRepository carts;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final PromoCodeRepository promoCodes;
    private final PricingService pricing;
    private final DeliveryStrategyFactory deliveryFactory;
    private final PaymentGatewayFactory paymentFactory;
    private final OrderCheck orderChecks;
    private final EventBus eventBus;
    private final ReviewRepository reviews;

    public CheckoutService(CartRepository carts, OrderRepository orders, PaymentRepository payments,
                           PromoCodeRepository promoCodes, PricingService pricing,
                           DeliveryStrategyFactory deliveryFactory, PaymentGatewayFactory paymentFactory,
                           OrderCheck orderChecks, EventBus eventBus, ReviewRepository reviews) {
        this.carts = carts;
        this.orders = orders;
        this.payments = payments;
        this.promoCodes = promoCodes;
        this.pricing = pricing;
        this.deliveryFactory = deliveryFactory;
        this.paymentFactory = paymentFactory;
        this.orderChecks = orderChecks;
        this.eventBus = eventBus;
        this.reviews = reviews;
    }

    // ---------- US-08, US-09: рәсімдеу ----------

    /** Тапсырысты сақтамай есептеу: сатып алушы «Рәсімдеу» батырмасын баспас бұрын соманы көреді */
    @Transactional(readOnly = true)
    public OrderPreview preview(Long buyerId, CheckoutRequest request) {
        Checkout checkout = calculate(buyerId, request, LocalDate.now());
        List<PreviewLine> lines = new ArrayList<>();
        checkout.linesByFarmer().values().forEach(farmerLines -> farmerLines.forEach(l -> lines.add(
                new PreviewLine(l.product().getId(), l.product().getName(), l.product().getFarmer().getFarmName(),
                        l.quantityKg(), l.price().base(), l.price().total(), l.price().discounts()))));
        BigDecimal itemsTotal = Money.round(lines.stream().map(PreviewLine::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return new OrderPreview(lines, Money.round(BigDecimal.valueOf(checkout.draft().totalWeightKg())),
                itemsTotal, checkout.deliveryTitle(), checkout.deliveryCost(),
                itemsTotal.add(checkout.deliveryCost()), checkout.promoCodeText());
    }

    public OrderResponse place(Long buyerId, CheckoutRequest request) {
        Checkout checkout = calculate(buyerId, request, LocalDate.now());
        CartEntity cart = checkout.cart();

        OrderEntity order = new OrderEntity(cart.getBuyer(), checkout.promoCode(), request.deliveryRegion(),
                request.deliveryMethod(), checkout.deliveryCost(), request.paymentMethod());

        // Ішкі тапсырыстарға бөлу: әр фермерге бөлек (sub_orders)
        checkout.linesByFarmer().forEach((farmer, lines) -> {
            SubOrderEntity subOrder = new SubOrderEntity(order, farmer);
            for (PricedLine line : lines) {
                subOrder.addItem(new OrderItemEntity(subOrder, line.product(), line.quantityKg(),
                        line.price().base(), line.price().total()));
            }
            order.addSubOrder(subOrder);
        });

        OrderEntity saved = orders.save(order); // cascade: sub_orders және order_items бірге сақталады
        cart.clear();
        return OrderResponse.of(saved, null);
    }

    // ---------- US-10: төлем ----------

    public OrderResponse pay(Long buyerId, Long orderId) {
        OrderEntity order = ownOrder(buyerId, orderId);
        if (!order.isPayable()) {
            throw new DomainException("ORDER_ALREADY_PROCESSED", "Бұл тапсырыс бұрын төленген немесе өңделуде", 409);
        }

        // Factory Method + Adapter: сервис қай провайдер екенін білмейді, тек PaymentGateway интерфейсін
        PaymentGateway gateway = paymentFactory.create(order.getPaymentMethod());
        PaymentGateway.PaymentResult result = gateway.pay(
                new PaymentGateway.PaymentRequest(String.valueOf(order.getId()), order.getTotal(), "KZT"));

        PaymentEntity payment = payments.findByOrderId(order.getId()).orElseGet(() -> new PaymentEntity(order));
        payment.record(result, order.getTotal());
        payments.save(payment);

        if (!result.success()) {
            order.markPaymentFailed();
        } else if (result.status() == PaymentGateway.Status.PENDING) {
            order.markAwaitingCash(); // қолма-қол: курьер кейін растайды
        } else {
            markPaid(order);
        }
        return OrderResponse.of(order, payment);
    }

    /** Курьер ақшаны алғанын растайды (қолма-қол төлем) */
    public OrderResponse confirmCash(Long orderId) {
        OrderEntity order = orders.findById(orderId)
                .orElseThrow(() -> new DomainException("NOT_FOUND", "Тапсырыс табылмады", 404));
        order.confirmCash();
        PaymentEntity payment = payments.findByOrderId(orderId).orElse(null);
        if (payment != null) {
            payment.confirm();
        }
        eventBus.publish(new OrderPaidEvent(order));
        return OrderResponse.of(order, payment);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> awaitingCash() {
        return orders.findByStatusOrderByIdDesc(Order.Status.AWAITING_CASH).stream()
                .map(o -> OrderResponse.of(o, payments.findByOrderId(o.getId()).orElse(null)))
                .toList();
    }

    // ---------- Сатып алушының тапсырыстары ----------

    @Transactional(readOnly = true)
    public List<OrderResponse> myOrders(Long buyerId) {
        List<OrderEntity> mine = orders.findByBuyerIdOrderByIdDesc(buyerId);
        // US-13: қай ішкі тапсырысқа пікір қалдырылғанын бір сұраумен аламыз
        List<Long> subOrderIds = mine.stream().flatMap(o -> o.getSubOrders().stream()).map(SubOrderEntity::getId).toList();
        Map<Long, Integer> ratings = subOrderIds.isEmpty() ? Map.of()
                : reviews.findBySubOrderIdIn(subOrderIds).stream()
                        .collect(Collectors.toMap(r -> r.getSubOrder().getId(), ReviewEntity::getRating));
        return mine.stream()
                .map(o -> OrderResponse.of(o, payments.findByOrderId(o.getId()).orElse(null), ratings))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long buyerId, Long orderId) {
        OrderEntity order = ownOrder(buyerId, orderId);
        return OrderResponse.of(order, payments.findByOrderId(orderId).orElse(null));
    }

    // ---------- Көмекші әдістер ----------

    private void markPaid(OrderEntity order) {
        order.markPaid();
        // Observer: қалдықты азайту мен хабарлама жіберуді тыңдаушылар өздері орындайды
        eventBus.publish(new OrderPaidEvent(order));
    }

    /** Себеттен тапсырыс жобасын құрастырып, барлық тексеру мен есептеуді орындайды */
    private Checkout calculate(Long buyerId, CheckoutRequest request, LocalDate today) {
        CartEntity cart = carts.findByBuyerId(buyerId)
                .filter(c -> !c.isEmpty())
                .orElseThrow(() -> new DomainException("CART_EMPTY", "Себет бос"));

        List<OrderDraft.Line> draftLines = new ArrayList<>();
        cart.getItems().forEach((product, kg) -> draftLines.add(new OrderDraft.Line(product, kg.doubleValue())));
        OrderDraft draft = new OrderDraft(String.valueOf(buyerId), request.deliveryRegion(),
                request.deliveryMethod(), draftLines);

        // 1. Chain of Responsibility: бір тексеру өтпесе, тізбек сол жерде тоқтайды
        orderChecks.handle(draft);

        PromoCodeEntity promo = resolvePromo(request.promoCode(), today);
        PromoCode promoDomain = promo == null ? null : promo.toDomain();

        // 2. Decorator: әр өнімнің бағасы жеңілдіктермен оралады, фермер бойынша топтаймыз
        Map<FarmerProfileEntity, List<PricedLine>> byFarmer = new LinkedHashMap<>();
        cart.getItems().forEach((product, kg) -> {
            PriceQuote price = pricing.calculate(product, kg.doubleValue(), promoDomain, today);
            byFarmer.computeIfAbsent(product.getFarmer(), f -> new ArrayList<>())
                    .add(new PricedLine(product, kg, price));
        });

        // 3–4. Factory Method + Strategy: жеткізу құнын тәсілге сай стратегия есептейді
        DeliveryCostStrategy delivery = deliveryFactory.create(request.deliveryMethod());
        BigDecimal deliveryCost = delivery.calculate(draft.totalWeightKg(), request.distanceKm());

        return new Checkout(cart, draft, promo, byFarmer, delivery.title(), deliveryCost);
    }

    private PromoCodeEntity resolvePromo(String code, LocalDate today) {
        if (code == null || code.isBlank()) {
            return null;
        }
        PromoCodeEntity promo = promoCodes.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new DomainException("PROMO_INVALID", "«" + code + "» промокоды табылмады"));
        if (promo.isExpired(today)) {
            throw new DomainException("PROMO_EXPIRED", "«" + code + "» промокодының мерзімі өтіп кеткен");
        }
        return promo;
    }

    private OrderEntity ownOrder(Long buyerId, Long orderId) {
        return orders.findById(orderId)
                .filter(o -> o.getBuyer().getId().equals(buyerId))
                .orElseThrow(() -> new DomainException("NOT_FOUND", "Тапсырыс табылмады", 404));
    }

    /** Бағасы есептелген себет жолы */
    record PricedLine(ProductEntity product, BigDecimal quantityKg, PriceQuote price) {
    }

    /** Есептеудің аралық нәтижесі (preview және place екеуі де қолданады) */
    record Checkout(CartEntity cart, OrderDraft draft, PromoCodeEntity promoCode,
                    Map<FarmerProfileEntity, List<PricedLine>> linesByFarmer,
                    String deliveryTitle, BigDecimal deliveryCost) {

        String promoCodeText() {
            return promoCode == null ? null : promoCode.getCode();
        }
    }
}
