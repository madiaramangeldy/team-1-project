package kz.agromarket.orders.application;

import kz.agromarket.orders.persistence.SubOrderEntity;

/** Observer оқиғасы: ішкі тапсырыстың жеткізу мәртебесі өзгерді (US-14) */
public record DeliveryStatusChangedEvent(SubOrderEntity subOrder) {
}
