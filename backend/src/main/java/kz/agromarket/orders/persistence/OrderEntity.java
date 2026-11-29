package kz.agromarket.orders.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import kz.agromarket.auth.persistence.UserEntity;
import kz.agromarket.common.DomainException;
import kz.agromarket.delivery.DeliveryMethod;
import kz.agromarket.orders.Order;
import kz.agromarket.payments.PaymentMethod;
import kz.agromarket.pricing.persistence.PromoCodeEntity;

/**
 * US-09. `orders` кестесі — сатып алушының бір тапсырысы.
 * Тапсырыс фермерлер бойынша ішкі тапсырыстарға (sub_orders) бөлінеді: 1 : N.
 *
 * Мәртебе ауысулары (күй машинасы):
 *   CREATED ──карта──▶ PAID
 *   CREATED ──карта қатесі──▶ PAYMENT_FAILED ──қайта төлеу──▶ PAID
 *   CREATED ──қолма-қол──▶ AWAITING_CASH ──курьер растады──▶ PAID
 */
@Entity
@Table(name = "orders")
public class OrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false)
    private UserEntity buyer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promo_code_id")
    private PromoCodeEntity promoCode;

    @Column(name = "delivery_region", nullable = false, length = 100)
    private String deliveryRegion;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_method", nullable = false, length = 20)
    private DeliveryMethod deliveryMethod;

    @Column(name = "delivery_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal deliveryCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 10)
    private PaymentMethod paymentMethod;

    @Column(name = "items_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal itemsTotal = BigDecimal.ZERO;

    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private Order.Status status = Order.Status.CREATED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** cascade = ALL: тапсырысты сақтасақ, ішкі тапсырыстар мен жолдар да бірге сақталады */
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<SubOrderEntity> subOrders = new ArrayList<>();

    protected OrderEntity() {
        // JPA үшін
    }

    public OrderEntity(UserEntity buyer, PromoCodeEntity promoCode, String deliveryRegion,
                       DeliveryMethod deliveryMethod, BigDecimal deliveryCost, PaymentMethod paymentMethod) {
        this.buyer = buyer;
        this.promoCode = promoCode;
        this.deliveryRegion = deliveryRegion;
        this.deliveryMethod = deliveryMethod;
        this.deliveryCost = deliveryCost;
        this.paymentMethod = paymentMethod;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /** Ішкі тапсырысты қосып, сомаларды қайта есептейді */
    public void addSubOrder(SubOrderEntity subOrder) {
        subOrders.add(subOrder);
        this.itemsTotal = subOrders.stream().map(SubOrderEntity::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        this.total = itemsTotal.add(deliveryCost);
    }

    // ---------- Мәртебе ауысулары ----------

    public boolean isPayable() {
        return status == Order.Status.CREATED || status == Order.Status.PAYMENT_FAILED;
    }

    public void markPaid() {
        this.status = Order.Status.PAID;
    }

    public void markAwaitingCash() {
        this.status = Order.Status.AWAITING_CASH;
    }

    public void markPaymentFailed() {
        this.status = Order.Status.PAYMENT_FAILED;
    }

    public void confirmCash() {
        if (status != Order.Status.AWAITING_CASH) {
            throw new DomainException("INVALID_STATUS", "Тапсырыс қолма-қол төлемді күтіп тұрған жоқ", 409);
        }
        markPaid();
    }

    public Long getId() { return id; }
    public UserEntity getBuyer() { return buyer; }
    public PromoCodeEntity getPromoCode() { return promoCode; }
    public String getDeliveryRegion() { return deliveryRegion; }
    public DeliveryMethod getDeliveryMethod() { return deliveryMethod; }
    public BigDecimal getDeliveryCost() { return deliveryCost; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public BigDecimal getItemsTotal() { return itemsTotal; }
    public BigDecimal getTotal() { return total; }
    public Order.Status getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<SubOrderEntity> getSubOrders() { return subOrders; }
}
