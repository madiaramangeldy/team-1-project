package kz.agromarket.catalog.application;

import kz.agromarket.common.EventBus;
import kz.agromarket.orders.application.OrderPaidEvent;
import kz.agromarket.orders.persistence.OrderItemEntity;
import kz.agromarket.orders.persistence.SubOrderEntity;
import org.springframework.stereotype.Component;

/**
 * Observer — тыңдаушы №1 (US-11): тапсырыс төленгенде өнім қалдығын азайтады.
 *
 * Тапсырыс сервисі бұл класты білмейді — тек оқиға жариялайды.
 * EventBus синхронды, сондықтан бұл әдіс төлеммен бір транзакцияда орындалады:
 * бір нәрсе қате болса, бәрі бірге кері қайтарылады (rollback).
 */
@Component
public class StockListener {

    public StockListener(EventBus eventBus) {
        eventBus.subscribe(OrderPaidEvent.class, this::onOrderPaid);
    }

    void onOrderPaid(OrderPaidEvent event) {
        for (SubOrderEntity subOrder : event.order().getSubOrders()) {
            for (OrderItemEntity item : subOrder.getItems()) {
                item.getProduct().decreaseStock(item.getQuantityKg());
            }
        }
    }
}
