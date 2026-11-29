package kz.agromarket.orders.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import kz.agromarket.delivery.DeliveryMethod;
import kz.agromarket.orders.DeliveryStatus;
import kz.agromarket.orders.Order;
import kz.agromarket.orders.persistence.OrderEntity;
import kz.agromarket.orders.persistence.OrderItemEntity;
import kz.agromarket.orders.persistence.SubOrderEntity;
import kz.agromarket.payments.PaymentGateway;
import kz.agromarket.payments.PaymentMethod;
import kz.agromarket.payments.persistence.PaymentEntity;
import kz.agromarket.pricing.PriceComponent;

/** Orders API-дің DTO-лары (US-08, US-09, US-10) */
public final class OrderDtos {

    private OrderDtos() {
    }

    /** POST /api/orders/preview және POST /api/orders */
    public record CheckoutRequest(
            @NotBlank(message = "Жеткізу өңірі міндетті") String deliveryRegion,
            @NotNull(message = "Жеткізу тәсілі міндетті") DeliveryMethod deliveryMethod,
            @PositiveOrZero(message = "Қашықтық теріс бола алмайды") double distanceKm,
            @NotNull(message = "Төлем тәсілі міндетті") PaymentMethod paymentMethod,
            String promoCode) {
    }

    // ---------- Алдын ала есеп (сақталмайды) ----------

    public record PreviewLine(Long productId, String productName, String farmName, BigDecimal quantityKg,
                              BigDecimal basePrice, BigDecimal total, List<PriceComponent.Discount> discounts) {
    }

    public record OrderPreview(List<PreviewLine> lines, BigDecimal totalWeightKg, BigDecimal itemsTotal,
                               String deliveryTitle, BigDecimal deliveryCost, BigDecimal total, String promoCode) {
    }

    // ---------- Сақталған тапсырыс ----------

    public record ItemResponse(Long productId, String productName, BigDecimal quantityKg,
                               BigDecimal basePrice, BigDecimal total) {

        public static ItemResponse of(OrderItemEntity i) {
            return new ItemResponse(i.getProduct().getId(), i.getProductName(), i.getQuantityKg(),
                    i.getBasePrice(), i.getTotal());
        }
    }

    /** myRating — сатып алушы қойған баға (US-13); null болса, әлі пікір жоқ */
    public record SubOrderResponse(Long id, Long farmerId, String farmName, BigDecimal total,
                                   DeliveryStatus deliveryStatus, String courierName, Integer myRating,
                                   List<ItemResponse> items) {

        public static SubOrderResponse of(SubOrderEntity s, Integer myRating) {
            return new SubOrderResponse(s.getId(), s.getFarmer().getId(), s.getFarmer().getFarmName(), s.getTotal(),
                    s.getDeliveryStatus(), s.getCourier() == null ? null : s.getCourier().getName(), myRating,
                    s.getItems().stream().map(ItemResponse::of).toList());
        }
    }

    public record PaymentInfo(String provider, String transactionId, BigDecimal amount, PaymentGateway.Status status) {

        public static PaymentInfo of(PaymentEntity p) {
            return p == null ? null
                    : new PaymentInfo(p.getProvider(), p.getTransactionId(), p.getAmount(), p.getStatus());
        }
    }

    public record OrderResponse(Long id, Order.Status status, LocalDateTime createdAt, String deliveryRegion,
                                DeliveryMethod deliveryMethod, BigDecimal deliveryCost, PaymentMethod paymentMethod,
                                String promoCode, BigDecimal itemsTotal, BigDecimal total,
                                List<SubOrderResponse> subOrders, PaymentInfo payment) {

        public static OrderResponse of(OrderEntity o, PaymentEntity payment) {
            return of(o, payment, Map.of());
        }

        /** ratings: ішкі тапсырыс id → сатып алушының бағасы */
        public static OrderResponse of(OrderEntity o, PaymentEntity payment, Map<Long, Integer> ratings) {
            return new OrderResponse(o.getId(), o.getStatus(), o.getCreatedAt(), o.getDeliveryRegion(),
                    o.getDeliveryMethod(), o.getDeliveryCost(), o.getPaymentMethod(),
                    o.getPromoCode() == null ? null : o.getPromoCode().getCode(),
                    o.getItemsTotal(), o.getTotal(),
                    o.getSubOrders().stream()
                            .map(s -> SubOrderResponse.of(s, s.getId() == null ? null : ratings.get(s.getId())))
                            .toList(),
                    PaymentInfo.of(payment));
        }
    }

    // ---------- Курьер (US-14) ----------

    /** cashToCollect — қолма-қол алынатын сома (карта арқылы төленсе, null) */
    public record DeliveryResponse(Long subOrderId, Long orderId, Order.Status orderStatus, DeliveryStatus deliveryStatus,
                                   DeliveryMethod deliveryMethod, String deliveryRegion, String farmName,
                                   String farmRegion, String buyerName, String buyerPhone, BigDecimal weightKg,
                                   BigDecimal total, BigDecimal cashToCollect, List<ItemResponse> items) {

        public static DeliveryResponse of(SubOrderEntity s) {
            OrderEntity o = s.getOrder();
            return new DeliveryResponse(s.getId(), o.getId(), o.getStatus(), s.getDeliveryStatus(),
                    o.getDeliveryMethod(), o.getDeliveryRegion(), s.getFarmer().getFarmName(),
                    s.getFarmer().getRegion().getName(), o.getBuyer().getName(), o.getBuyer().getPhone(),
                    s.totalWeightKg(), s.getTotal(), o.getStatus() == Order.Status.AWAITING_CASH ? o.getTotal() : null,
                    s.getItems().stream().map(ItemResponse::of).toList());
        }
    }

    // ---------- Фермер кабинеті (US-11, US-12) ----------

    /** Фермер тек өз ішкі тапсырысын көреді (басқа фермерлердің өнімдері көрінбейді) */
    public record FarmerOrderResponse(Long subOrderId, Long orderId, Order.Status orderStatus, LocalDateTime createdAt,
                                      String deliveryRegion, DeliveryMethod deliveryMethod, BigDecimal total,
                                      DeliveryStatus deliveryStatus, List<ItemResponse> items) {

        public static FarmerOrderResponse of(SubOrderEntity s) {
            OrderEntity o = s.getOrder();
            return new FarmerOrderResponse(s.getId(), o.getId(), o.getStatus(), o.getCreatedAt(),
                    o.getDeliveryRegion(), o.getDeliveryMethod(), s.getTotal(), s.getDeliveryStatus(),
                    s.getItems().stream().map(ItemResponse::of).toList());
        }
    }

    public record ProductSalesLine(String productName, BigDecimal soldKg, BigDecimal revenue) {
    }

    /** Бір күндегі түсім (апталық график үшін) */
    public record DaySales(LocalDate day, BigDecimal revenue) {
    }

    public record FarmerStats(long paidOrders, BigDecimal soldKg, BigDecimal revenue, List<ProductSalesLine> products,
                              List<DaySales> lastWeek) {
    }
}
