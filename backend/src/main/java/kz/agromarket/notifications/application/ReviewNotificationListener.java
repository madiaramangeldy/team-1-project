package kz.agromarket.notifications.application;

import kz.agromarket.common.EventBus;
import kz.agromarket.notifications.persistence.NotificationEntity;
import kz.agromarket.notifications.persistence.NotificationRepository;
import kz.agromarket.reviews.application.ReviewCreatedEvent;
import kz.agromarket.reviews.persistence.ReviewEntity;
import org.springframework.stereotype.Component;

/** Observer — US-13: фермерге жаңа пікір туралы хабарлайды */
@Component
public class ReviewNotificationListener {

    private final NotificationRepository notifications;

    public ReviewNotificationListener(EventBus eventBus, NotificationRepository notifications) {
        this.notifications = notifications;
        eventBus.subscribe(ReviewCreatedEvent.class, this::onReview);
    }

    void onReview(ReviewCreatedEvent event) {
        ReviewEntity r = event.review();
        String stars = "★".repeat(r.getRating()) + "☆".repeat(5 - r.getRating());
        notifications.save(new NotificationEntity(r.getFarmer().getUser(),
                "Жаңа пікір " + stars + (r.getComment() == null ? "" : ": «" + r.getComment() + "»")));
    }
}
