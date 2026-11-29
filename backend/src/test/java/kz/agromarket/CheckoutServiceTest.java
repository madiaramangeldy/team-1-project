package kz.agromarket;

import static kz.agromarket.JpaFixtures.approvedFarmer;
import static kz.agromarket.JpaFixtures.kg;
import static kz.agromarket.JpaFixtures.product;
import static kz.agromarket.JpaFixtures.user;
import static kz.agromarket.JpaFixtures.withId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import kz.agromarket.auth.Role;
import kz.agromarket.auth.persistence.UserEntity;
import kz.agromarket.cart.persistence.CartEntity;
import kz.agromarket.cart.persistence.CartRepository;
import kz.agromarket.catalog.application.StockListener;
import kz.agromarket.catalog.persistence.ProductEntity;
import kz.agromarket.common.DomainException;
import kz.agromarket.common.EventBus;
import kz.agromarket.delivery.DeliveryMethod;
import kz.agromarket.delivery.DeliveryStrategyFactory;
import kz.agromarket.orders.Order;
import kz.agromarket.orders.OrderChecks;
import kz.agromarket.orders.application.CheckoutService;
import kz.agromarket.orders.application.OrderPaidEvent;
import kz.agromarket.orders.persistence.OrderEntity;
import kz.agromarket.orders.persistence.OrderRepository;
import kz.agromarket.orders.web.OrderDtos.CheckoutRequest;
import kz.agromarket.orders.web.OrderDtos.OrderPreview;
import kz.agromarket.orders.web.OrderDtos.OrderResponse;
import kz.agromarket.payments.PaymentGatewayFactory;
import kz.agromarket.payments.PaymentMethod;
import kz.agromarket.payments.persistence.PaymentRepository;
import kz.agromarket.pricing.PricingService;
import kz.agromarket.pricing.persistence.PromoCodeEntity;
import kz.agromarket.pricing.persistence.PromoCodeRepository;
import kz.agromarket.reviews.persistence.ReviewRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Тапсырыс сценарийі толығымен (дерекқорсыз).
 * Репозиторийлер — Mockito, ал паттерндер (Chain, Decorator, Strategy, Factory, Adapter, Observer) — нақты кластар.
 */
@DisplayName("US-08 – US-11. Тапсырыс: рәсімдеу және төлеу (дерекқор нұсқасы)")
class CheckoutServiceTest {

    private final CartRepository carts = mock(CartRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final PromoCodeRepository promoCodes = mock(PromoCodeRepository.class);
    private final EventBus eventBus = new EventBus();

    private final CheckoutService checkout = new CheckoutService(carts, orders, payments, promoCodes,
            new PricingService(), DeliveryStrategyFactory.withDefaults(),
            new PaymentGatewayFactory(PaymentGatewayFactory.CardProvider.STRIPE),
            OrderChecks.build(List.of("Алматы", "Астана", "Алматы облысы")), eventBus, mock(ReviewRepository.class));

    private final UserEntity buyer = user(1, "cafe@mail.kz", Role.BUYER);
    // Екі түрлі фермер — тапсырыс екі ішкі тапсырысқа бөлінуі керек
    private final ProductEntity tomato = product(10, approvedFarmer(1, "Айдар", "Алматы облысы"), "Қызанақ", 600, 500);
    private final ProductEntity honey = product(20, approvedFarmer(2, "Гүлнар", "Астана"), "Бал", 4500, 50);
    private final CartEntity cart = new CartEntity(buyer);
    private OrderEntity saved; // репозиторий «сақтаған» соңғы тапсырыс

    CheckoutServiceTest() {
        tomato.setDiscounts(BigDecimal.TEN, null, null, null); // 50 кг-нан бастап 10%
        when(carts.findByBuyerId(1L)).thenReturn(Optional.of(cart));
        when(orders.save(any(OrderEntity.class))).thenAnswer(inv -> {
            saved = withId((OrderEntity) inv.getArgument(0), 77);
            return saved;
        });
    }

    private static CheckoutRequest request(String region, DeliveryMethod method, PaymentMethod payment, String promo) {
        return new CheckoutRequest(region, method, 0, payment, promo);
    }

    private static CheckoutRequest cityCard() {
        return request("Алматы", DeliveryMethod.CITY_COURIER, PaymentMethod.CARD, null);
    }

    @Test
    @DisplayName("US-06, US-08: preview — көтерме жеңілдік және курьер құны (Decorator + Strategy)")
    void previewAppliesDiscountAndDelivery() {
        cart.add(tomato, kg(60)); // 60 × 600 = 36 000, −10% = 32 400

        OrderPreview preview = checkout.preview(1L, cityCard());

        assertEquals(new BigDecimal("36000.00"), preview.lines().get(0).basePrice());
        assertEquals(new BigDecimal("32400.00"), preview.itemsTotal());
        assertEquals(new BigDecimal("1500.00"), preview.deliveryCost());
        assertEquals(new BigDecimal("33900.00"), preview.total());
        assertEquals(1, preview.lines().get(0).discounts().size());
        verify(orders, never()).save(any());
    }

    @Test
    @DisplayName("US-09: тапсырыс фермерлер бойынша ішкі тапсырыстарға бөлінеді, себет тазаланады")
    void placeSplitsByFarmerAndClearsCart() {
        cart.add(tomato, kg(10));
        cart.add(honey, kg(2));

        OrderResponse order = checkout.place(1L, cityCard());

        assertEquals(2, order.subOrders().size());
        assertEquals(new BigDecimal("6000.00"), order.subOrders().get(0).total()); // 10 × 600
        assertEquals(new BigDecimal("9000.00"), order.subOrders().get(1).total()); // 2 × 4500
        assertEquals(new BigDecimal("16500.00"), order.total());                  // + 1500 жеткізу
        assertEquals(Order.Status.CREATED, order.status());
        assertTrue(cart.isEmpty());
    }

    @Test
    @DisplayName("US-09: бос себеттен тапсырыс жасалмайды")
    void emptyCart() {
        DomainException e = assertThrows(DomainException.class, () -> checkout.place(1L, cityCard()));
        assertEquals("CART_EMPTY", e.getCode());
    }

    @Test
    @DisplayName("US-08: Chain — жеткізу жоқ өңір тоқтатылады, тапсырыс сақталмайды")
    void unsupportedRegionStopsChain() {
        cart.add(tomato, kg(10));
        CheckoutRequest shymkent = request("Шымкент", DeliveryMethod.CITY_COURIER, PaymentMethod.CARD, null);

        DomainException e = assertThrows(DomainException.class, () -> checkout.place(1L, shymkent));
        assertEquals("REGION_NOT_SUPPORTED", e.getCode());
        verify(orders, never()).save(any());
    }

    @Test
    @DisplayName("US-08: Chain — 5 кг-нан аз тапсырыс қабылданбайды")
    void minWeight() {
        cart.add(tomato, kg(3));
        DomainException e = assertThrows(DomainException.class, () -> checkout.place(1L, cityCard()));
        assertEquals("MIN_WEIGHT", e.getCode());
    }

    @Test
    @DisplayName("US-07: промокод AGRO10 барлық өнімге қолданылады")
    void promoCodeApplied() {
        cart.add(tomato, kg(10)); // 6000 → −10% = 5400
        when(promoCodes.findByCodeIgnoreCase("agro10")).thenReturn(Optional.of(
                new PromoCodeEntity("AGRO10", BigDecimal.TEN, LocalDate.now().plusDays(30))));

        OrderPreview preview = checkout.preview(1L,
                request("Алматы", DeliveryMethod.PICKUP, PaymentMethod.CARD, "agro10"));

        assertEquals(new BigDecimal("5400.00"), preview.itemsTotal());
        assertEquals(new BigDecimal("0.00"), preview.deliveryCost()); // өзі алып кетеді
        assertEquals("AGRO10", preview.promoCode());
    }

    @Test
    @DisplayName("US-07: мерзімі өткен промокод қабылданбайды")
    void expiredPromo() {
        cart.add(tomato, kg(10));
        when(promoCodes.findByCodeIgnoreCase("OLD5")).thenReturn(Optional.of(
                new PromoCodeEntity("OLD5", BigDecimal.valueOf(5), LocalDate.of(2020, 1, 1))));

        DomainException e = assertThrows(DomainException.class, () -> checkout.preview(1L,
                request("Алматы", DeliveryMethod.PICKUP, PaymentMethod.CARD, "OLD5")));
        assertEquals("PROMO_EXPIRED", e.getCode());
    }

    @Test
    @DisplayName("US-10, US-11: карта → PAID, Observer қалдықты азайтады")
    void cardPaymentPaysAndDecreasesStock() {
        new StockListener(eventBus);
        OrderEntity order = placeOrder(PaymentMethod.CARD);

        OrderResponse paid = checkout.pay(1L, 77L);

        assertEquals(Order.Status.PAID, paid.status());
        assertEquals("stripe", paid.payment().provider());
        assertEquals(0, new BigDecimal("490").compareTo(tomato.getStockKg())); // 500 − 10
        assertEquals(Order.Status.PAID, order.getStatus());
    }

    @Test
    @DisplayName("US-10: қолма-қол → AWAITING_CASH, курьер растағаннан кейін ғана PAID")
    void cashPaymentWaitsForCourier() {
        int[] events = {0};
        eventBus.subscribe(OrderPaidEvent.class, e -> events[0]++);
        placeOrder(PaymentMethod.CASH);

        assertEquals(Order.Status.AWAITING_CASH, checkout.pay(1L, 77L).status());
        assertEquals(0, events[0]); // әзірге «төленді» оқиғасы жоқ

        assertEquals(Order.Status.PAID, checkout.confirmCash(77L).status());
        assertEquals(1, events[0]);
    }

    @Test
    @DisplayName("US-10: төленген тапсырысты қайта төлеуге болмайды — 409")
    void cannotPayTwice() {
        placeOrder(PaymentMethod.CARD);
        checkout.pay(1L, 77L);

        DomainException e = assertThrows(DomainException.class, () -> checkout.pay(1L, 77L));
        assertEquals(409, e.getStatus());
    }

    @Test
    @DisplayName("US-09: басқа сатып алушының тапсырысы көрінбейді — 404")
    void foreignOrderHidden() {
        placeOrder(PaymentMethod.CARD);

        DomainException e = assertThrows(DomainException.class, () -> checkout.get(2L, 77L));
        assertEquals(404, e.getStatus());
    }

    /** Себетке 10 кг қызанақ салып, тапсырыс жасайды; репозиторий оны id=77 бойынша қайтарады */
    private OrderEntity placeOrder(PaymentMethod method) {
        cart.add(tomato, kg(10));
        checkout.place(1L, request("Алматы", DeliveryMethod.CITY_COURIER, method, null));
        when(orders.findById(77L)).thenReturn(Optional.of(saved));
        return saved;
    }
}
