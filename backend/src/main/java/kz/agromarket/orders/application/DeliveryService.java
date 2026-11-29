package kz.agromarket.orders.application;

import java.util.List;
import java.util.function.Consumer;
import kz.agromarket.auth.persistence.FarmerProfileRepository;
import kz.agromarket.auth.persistence.UserRepository;
import kz.agromarket.common.DomainException;
import kz.agromarket.common.EventBus;
import kz.agromarket.delivery.DeliveryMethod;
import kz.agromarket.orders.DeliveryStatus;
import kz.agromarket.orders.Order;
import kz.agromarket.orders.persistence.SubOrderEntity;
import kz.agromarket.orders.persistence.SubOrderRepository;
import kz.agromarket.orders.web.OrderDtos.DeliveryResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-14: жеткізу мәртебесі.
 * Ауысу ережелерін сервис емес, DeliveryStatus (State паттерні) шешеді —
 * сервис тек «кім» әрекет етіп жатқанын тексеріп, оқиға жариялайды (Observer).
 */
@Service
@Transactional
public class DeliveryService {

    /** Курьерге тек төленген немесе қолма-қол төленетін тапсырыстар көрінеді */
    private static final List<Order.Status> DELIVERABLE = List.of(Order.Status.PAID, Order.Status.AWAITING_CASH);

    private final SubOrderRepository subOrders;
    private final UserRepository users;
    private final FarmerProfileRepository farmers;
    private final EventBus eventBus;

    public DeliveryService(SubOrderRepository subOrders, UserRepository users, FarmerProfileRepository farmers,
                           EventBus eventBus) {
        this.subOrders = subOrders;
        this.users = users;
        this.farmers = farmers;
        this.eventBus = eventBus;
    }

    // ---------- Курьер ----------

    @Transactional(readOnly = true)
    public List<DeliveryResponse> available() {
        return subOrders.availableForCouriers(DeliveryStatus.NEW, DELIVERABLE, DeliveryMethod.PICKUP).stream()
                .map(DeliveryResponse::of)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DeliveryResponse> mine(Long courierId) {
        return subOrders.findByCourierIdOrderByIdDesc(courierId).stream().map(DeliveryResponse::of).toList();
    }

    public DeliveryResponse take(Long courierId, Long subOrderId) {
        return change(subOrderId, s -> {
            requireDeliverable(s);
            s.assignTo(users.getReferenceById(courierId));
        });
    }

    public DeliveryResponse pickUp(Long courierId, Long subOrderId) {
        return change(subOrderId, s -> s.pickUp(courierId));
    }

    public DeliveryResponse deliver(Long courierId, Long subOrderId) {
        return change(subOrderId, s -> s.deliver(courierId));
    }

    // ---------- Фермер: өзі алып кету ----------

    public DeliveryResponse handOver(Long farmerUserId, Long subOrderId) {
        Long farmerId = farmers.findByUserId(farmerUserId)
                .orElseThrow(() -> new DomainException("NOT_FOUND", "Фермер профилі табылмады", 404))
                .getId();
        return change(subOrderId, s -> {
            if (!s.getFarmer().getId().equals(farmerId)) {
                throw new DomainException("FORBIDDEN", "Бұл сіздің тапсырысыңыз емес", 403);
            }
            requireDeliverable(s);
            s.handOver();
        });
    }

    // ---------- Көмекші ----------

    /** Мәртебені өзгертіп, Observer оқиғасын жариялайды (сатып алушыға хабарлама) */
    private DeliveryResponse change(Long subOrderId, Consumer<SubOrderEntity> action) {
        SubOrderEntity subOrder = subOrders.findById(subOrderId)
                .orElseThrow(() -> new DomainException("NOT_FOUND", "Тапсырыс табылмады", 404));
        action.accept(subOrder);
        eventBus.publish(new DeliveryStatusChangedEvent(subOrder));
        return DeliveryResponse.of(subOrder);
    }

    private static void requireDeliverable(SubOrderEntity subOrder) {
        if (!DELIVERABLE.contains(subOrder.getOrder().getStatus())) {
            throw new DomainException("NOT_PAID", "Тапсырыс әлі төленбеген", 409);
        }
    }
}
