package kz.agromarket.orders.application;

import kz.agromarket.orders.persistence.OrderEntity;

/**
 * Observer паттернінің оқиғасы: «тапсырыс төленді».
 * CheckoutService оны EventBus-қа жариялайды да, кім тыңдайтынын білмейді.
 * Тыңдаушылар: StockListener (қалдық азаяды), OrderNotificationListener (хабарламалар).
 */
public record OrderPaidEvent(OrderEntity order) {
}
