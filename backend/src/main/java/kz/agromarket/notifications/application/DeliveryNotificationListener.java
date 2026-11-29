package kz.agromarket.notifications.application;

import kz.agromarket.common.EventBus;
import kz.agromarket.notifications.persistence.NotificationEntity;
import kz.agromarket.notifications.persistence.NotificationRepository;
import kz.agromarket.orders.application.DeliveryStatusChangedEvent;
import kz.agromarket.orders.persistence.SubOrderEntity;
import org.springframework.stereotype.Component;

/** Observer — US-14: жеткізу мәртебесі өзгергенде сатып алушыға хабарлайды */
@Component
public class DeliveryNotificationListener {

    private final NotificationRepository notifications;

    public DeliveryNotificationListener(EventBus eventBus, NotificationRepository notifications) {
        this.notifications = notifications;
        eventBus.subscribe(DeliveryStatusChangedEvent.class, this::onStatusChanged);
    }

    void onStatusChanged(DeliveryStatusChangedEvent event) {
        SubOrderEntity s = event.subOrder();
        String prefix = "Тапсырыс №" + s.getOrder().getId() + " (" + s.getFarmer().getFarmName() + "): ";
        String text = switch (s.getDeliveryStatus()) {
            case ASSIGNED -> "курьер тағайындалды.";
            case PICKED_UP -> "курьер өнімді алды, жолда.";
            case DELIVERED -> "жеткізілді. Фермерге пікір қалдырыңыз!";
            case NEW -> null;
        };
        if (text != null) {
            notifications.save(new NotificationEntity(s.getOrder().getBuyer(), prefix + text));
        }
    }
}
