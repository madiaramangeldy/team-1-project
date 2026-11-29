package kz.agromarket;

import static kz.agromarket.JpaFixtures.approvedFarmer;
import static kz.agromarket.JpaFixtures.user;
import static kz.agromarket.JpaFixtures.withId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import kz.agromarket.auth.Role;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.auth.persistence.FarmerProfileRepository;
import kz.agromarket.common.DomainException;
import kz.agromarket.common.EventBus;
import kz.agromarket.delivery.DeliveryMethod;
import kz.agromarket.notifications.application.ReviewNotificationListener;
import kz.agromarket.notifications.persistence.NotificationEntity;
import kz.agromarket.notifications.persistence.NotificationRepository;
import kz.agromarket.orders.persistence.OrderEntity;
import kz.agromarket.orders.persistence.SubOrderEntity;
import kz.agromarket.orders.persistence.SubOrderRepository;
import kz.agromarket.payments.PaymentMethod;
import kz.agromarket.reviews.application.ReviewService;
import kz.agromarket.reviews.persistence.ReviewEntity;
import kz.agromarket.reviews.persistence.ReviewRepository;
import kz.agromarket.reviews.web.ReviewDtos.ReviewRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("US-13. Пікірлер және рейтинг")
class ReviewTest {

    private final ReviewRepository reviews = mock(ReviewRepository.class);
    private final SubOrderRepository subOrders = mock(SubOrderRepository.class);
    private final NotificationRepository notifications = mock(NotificationRepository.class);
    private final EventBus eventBus = new EventBus();
    private final ReviewService service = new ReviewService(reviews, subOrders, mock(FarmerProfileRepository.class),
            eventBus);

    private final FarmerProfileEntity farmer = approvedFarmer(1, "Айдар", "Алматы облысы");
    private final SubOrderEntity sub;

    ReviewTest() {
        new ReviewNotificationListener(eventBus, notifications);
        OrderEntity order = new OrderEntity(user(1, "cafe@mail.kz", Role.BUYER), null, "Алматы",
                DeliveryMethod.PICKUP, BigDecimal.ZERO, PaymentMethod.CARD);
        order.markPaid();
        sub = withId(new SubOrderEntity(order, farmer), 50);
        when(subOrders.findById(50L)).thenReturn(Optional.of(sub));
        when(reviews.save(any(ReviewEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviews.averageRating(1L)).thenReturn(4.666);
    }

    @Test
    @DisplayName("US-13: жеткізілмеген тапсырысқа пікір қалдыруға болмайды")
    void onlyAfterDelivery() {
        DomainException e = assertThrows(DomainException.class,
                () -> service.create(1L, new ReviewRequest(50L, 5, "Керемет")));
        assertEquals("NOT_DELIVERED", e.getCode());
    }

    @Test
    @DisplayName("US-13: пікірден кейін фермер рейтингі орташа бағамен жаңарады, фермерге хабарлама")
    void reviewUpdatesRating() {
        sub.handOver(); // өзі алып кетті → DELIVERED

        assertEquals(5, service.create(1L, new ReviewRequest(50L, 5, "Керемет қызанақ")).rating());
        assertEquals(new BigDecimal("4.7"), farmer.getRating());
        verify(notifications).save(any(NotificationEntity.class));
    }

    @Test
    @DisplayName("US-13: бір тапсырысқа бір пікір")
    void onlyOnce() {
        sub.handOver();
        when(reviews.existsBySubOrderId(50L)).thenReturn(true);

        DomainException e = assertThrows(DomainException.class,
                () -> service.create(1L, new ReviewRequest(50L, 4, null)));
        assertEquals("ALREADY_REVIEWED", e.getCode());
    }

    @Test
    @DisplayName("US-13: басқа сатып алушының тапсырысына пікір қалдыруға болмайды — 404")
    void foreignOrder() {
        sub.handOver();
        DomainException e = assertThrows(DomainException.class,
                () -> service.create(2L, new ReviewRequest(50L, 1, null)));
        assertEquals(404, e.getStatus());
    }
}
