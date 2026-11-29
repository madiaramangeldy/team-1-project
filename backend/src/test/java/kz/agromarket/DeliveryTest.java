package kz.agromarket;

import static kz.agromarket.JpaFixtures.approvedFarmer;
import static kz.agromarket.JpaFixtures.product;
import static kz.agromarket.JpaFixtures.user;
import static kz.agromarket.JpaFixtures.withId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import kz.agromarket.auth.Role;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.auth.persistence.FarmerProfileRepository;
import kz.agromarket.auth.persistence.UserEntity;
import kz.agromarket.auth.persistence.UserRepository;
import kz.agromarket.common.DomainException;
import kz.agromarket.common.EventBus;
import kz.agromarket.delivery.DeliveryMethod;
import kz.agromarket.notifications.application.DeliveryNotificationListener;
import kz.agromarket.notifications.persistence.NotificationEntity;
import kz.agromarket.notifications.persistence.NotificationRepository;
import kz.agromarket.orders.DeliveryStatus;
import kz.agromarket.orders.application.DeliveryService;
import kz.agromarket.orders.persistence.OrderEntity;
import kz.agromarket.orders.persistence.OrderItemEntity;
import kz.agromarket.orders.persistence.SubOrderEntity;
import kz.agromarket.orders.persistence.SubOrderRepository;
import kz.agromarket.payments.PaymentMethod;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** US-14: жеткізу мәртебесі — State паттерні және курьер/фермер ережелері */
@DisplayName("US-14. Жеткізу мәртебесі (State)")
class DeliveryTest {

    private final SubOrderRepository subOrders = mock(SubOrderRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final FarmerProfileRepository farmers = mock(FarmerProfileRepository.class);
    private final NotificationRepository notifications = mock(NotificationRepository.class);
    private final EventBus eventBus = new EventBus();
    private final DeliveryService service = new DeliveryService(subOrders, users, farmers, eventBus);

    private final UserEntity courier = user(6, "courier@agromarket.kz", Role.COURIER);
    private final FarmerProfileEntity farmer = approvedFarmer(1, "Айдар", "Алматы облысы");

    DeliveryTest() {
        new DeliveryNotificationListener(eventBus, notifications);
        when(users.getReferenceById(6L)).thenReturn(courier);
        when(users.getReferenceById(7L)).thenReturn(user(7, "other@agromarket.kz", Role.COURIER));
        when(farmers.findByUserId(101L)).thenReturn(Optional.of(farmer));
    }

    /** id=50 ішкі тапсырыс: 10 кг қызанақ, тапсырыс төленген (paid=true) немесе жоқ */
    private SubOrderEntity subOrder(DeliveryMethod method, boolean paid) {
        OrderEntity order = withId(new OrderEntity(user(1, "cafe@mail.kz", Role.BUYER), null, "Алматы", method,
                BigDecimal.ZERO, PaymentMethod.CARD), 9);
        if (paid) {
            order.markPaid();
        }
        SubOrderEntity sub = withId(new SubOrderEntity(order, farmer), 50);
        sub.addItem(new OrderItemEntity(sub, product(10, farmer, "Қызанақ", 600, 100), BigDecimal.TEN,
                BigDecimal.valueOf(6000), BigDecimal.valueOf(6000)));
        order.addSubOrder(sub);
        when(subOrders.findById(50L)).thenReturn(Optional.of(sub));
        return sub;
    }

    @Test
    @DisplayName("State: мәртебе тек ретімен ауысады NEW → ASSIGNED → PICKED_UP → DELIVERED")
    void stateTransitions() {
        assertEquals(DeliveryStatus.DELIVERED, DeliveryStatus.NEW.assign().pickUp().deliver());
        assertEquals(DeliveryStatus.DELIVERED, DeliveryStatus.NEW.handOver());

        DomainException e = assertThrows(DomainException.class, DeliveryStatus.NEW::deliver);
        assertEquals(409, e.getStatus());
        assertThrows(DomainException.class, DeliveryStatus.DELIVERED::assign);
        assertThrows(DomainException.class, DeliveryStatus.ASSIGNED::deliver);
    }

    @Test
    @DisplayName("US-14: курьер тапсырысты алып, жеткізеді; сатып алушыға әр қадамда хабарлама (Observer)")
    void courierFullFlow() {
        SubOrderEntity sub = subOrder(DeliveryMethod.CITY_COURIER, true);

        service.take(6L, 50L);
        service.pickUp(6L, 50L);
        assertEquals(DeliveryStatus.DELIVERED, service.deliver(6L, 50L).deliveryStatus());

        assertEquals(courier, sub.getCourier());
        verify(notifications, org.mockito.Mockito.times(3)).save(any(NotificationEntity.class));
    }

    @Test
    @DisplayName("US-14: басқа курьердің тапсырысын жаңартуға болмайды — 403")
    void otherCourierForbidden() {
        subOrder(DeliveryMethod.CITY_COURIER, true);
        service.take(6L, 50L);

        DomainException e = assertThrows(DomainException.class, () -> service.pickUp(7L, 50L));
        assertEquals(403, e.getStatus());
    }

    @Test
    @DisplayName("US-14: төленбеген тапсырысты курьер ала алмайды")
    void unpaidCannotBeTaken() {
        subOrder(DeliveryMethod.CITY_COURIER, false);
        DomainException e = assertThrows(DomainException.class, () -> service.take(6L, 50L));
        assertEquals("NOT_PAID", e.getCode());
        verify(notifications, never()).save(any());
    }

    @Test
    @DisplayName("US-14: өзі алып кету — курьер емес, фермер береді")
    void pickupHandedOverByFarmer() {
        subOrder(DeliveryMethod.PICKUP, true);

        assertThrows(DomainException.class, () -> service.take(6L, 50L));
        assertEquals(DeliveryStatus.DELIVERED, service.handOver(101L, 50L).deliveryStatus());
    }
}
