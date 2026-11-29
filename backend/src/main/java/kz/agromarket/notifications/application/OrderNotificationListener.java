package kz.agromarket.notifications.application;

import java.math.BigDecimal;
import kz.agromarket.common.EventBus;
import kz.agromarket.notifications.persistence.NotificationEntity;
import kz.agromarket.notifications.persistence.NotificationRepository;
import kz.agromarket.orders.application.OrderPaidEvent;
import kz.agromarket.orders.persistence.OrderEntity;
import kz.agromarket.orders.persistence.SubOrderEntity;
import org.springframework.stereotype.Component;

/**
 * Observer — тыңдаушы №2 (US-11): тапсырыс төленгенде хабарлама жібереді.
 *  - әр фермерге: «жаңа тапсырыс, өнімді дайындаңыз» (тек өз бөлігі туралы);
 *  - сатып алушыға: «тапсырыс төленді».
 *
 * Ертең SMS немесе email керек болса — жаңа тыңдаушы жазамыз, CheckoutService өзгермейді (SOLID — O).
 */
@Component
public class OrderNotificationListener {

    private final NotificationRepository notifications;

    public OrderNotificationListener(EventBus eventBus, NotificationRepository notifications) {
        this.notifications = notifications;
        eventBus.subscribe(OrderPaidEvent.class, this::onOrderPaid);
    }

    void onOrderPaid(OrderPaidEvent event) {
        OrderEntity order = event.order();
        for (SubOrderEntity subOrder : order.getSubOrders()) {
            notifications.save(new NotificationEntity(subOrder.getFarmer().getUser(),
                    "Жаңа төленген тапсырыс №" + order.getId() + ": " + plain(subOrder.totalWeightKg()) + " кг, "
                            + plain(subOrder.getTotal()) + " ₸. Өнімді дайындаңыз."));
        }
        notifications.save(new NotificationEntity(order.getBuyer(),
                "Тапсырыс №" + order.getId() + " төленді. Сомасы: " + plain(order.getTotal()) + " ₸."));
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
