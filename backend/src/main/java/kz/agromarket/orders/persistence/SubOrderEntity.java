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
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.auth.persistence.UserEntity;
import kz.agromarket.common.DomainException;
import kz.agromarket.delivery.DeliveryMethod;
import kz.agromarket.orders.DeliveryStatus;

/**
 * `sub_orders` кестесі — тапсырыстың бір фермерге тиесілі бөлігі.
 * Мысалы: қызанақ Айдардан, бал Гүлнардан → бір тапсырыс, екі ішкі тапсырыс.
 * Әр фермер тек өз бөлігін көреді және өз курьерімен жібереді.
 */
@Entity
@Table(name = "sub_orders")
public class SubOrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private OrderEntity order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false)
    private FarmerProfileEntity farmer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "courier_id")
    private UserEntity courier;

    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 20)
    private DeliveryStatus deliveryStatus = DeliveryStatus.NEW;

    @OneToMany(mappedBy = "subOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderItemEntity> items = new ArrayList<>();

    protected SubOrderEntity() {
        // JPA үшін
    }

    public SubOrderEntity(OrderEntity order, FarmerProfileEntity farmer) {
        this.order = order;
        this.farmer = farmer;
    }

    public void addItem(OrderItemEntity item) {
        items.add(item);
        this.total = items.stream().map(OrderItemEntity::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ---------- US-14: жеткізу (State паттерні — ауысу ережелері DeliveryStatus-та) ----------

    public void assignTo(UserEntity courier) {
        requireCourierDelivery();
        this.deliveryStatus = deliveryStatus.assign();
        this.courier = courier;
    }

    public void pickUp(Long courierId) {
        requireCourier(courierId);
        this.deliveryStatus = deliveryStatus.pickUp();
    }

    public void deliver(Long courierId) {
        requireCourier(courierId);
        this.deliveryStatus = deliveryStatus.deliver();
    }

    /** Өзі алып кету: фермер өнімді берді */
    public void handOver() {
        if (order.getDeliveryMethod() != DeliveryMethod.PICKUP) {
            throw new DomainException("INVALID_DELIVERY_STATUS", "Бұл тапсырысты курьер жеткізеді", 409);
        }
        this.deliveryStatus = deliveryStatus.handOver();
    }

    private void requireCourierDelivery() {
        if (order.getDeliveryMethod() == DeliveryMethod.PICKUP) {
            throw new DomainException("INVALID_DELIVERY_STATUS", "Сатып алушы өзі алып кетеді — курьер керек емес", 409);
        }
    }

    private void requireCourier(Long courierId) {
        if (courier == null || !courier.getId().equals(courierId)) {
            throw new DomainException("FORBIDDEN", "Бұл тапсырыс сізге тағайындалмаған", 403);
        }
    }

    public BigDecimal totalWeightKg() {
        return items.stream().map(OrderItemEntity::getQuantityKg).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() { return id; }
    public OrderEntity getOrder() { return order; }
    public FarmerProfileEntity getFarmer() { return farmer; }
    public UserEntity getCourier() { return courier; }
    public BigDecimal getTotal() { return total; }
    public DeliveryStatus getDeliveryStatus() { return deliveryStatus; }
    public List<OrderItemEntity> getItems() { return items; }
}
