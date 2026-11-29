package kz.agromarket.analytics.application;

import java.time.LocalDate;
import kz.agromarket.analytics.persistence.FarmerSalesEntity;
import kz.agromarket.analytics.persistence.FarmerSalesRepository;
import kz.agromarket.common.EventBus;
import kz.agromarket.orders.application.OrderPaidEvent;
import kz.agromarket.orders.persistence.OrderItemEntity;
import kz.agromarket.orders.persistence.SubOrderEntity;
import org.springframework.stereotype.Component;

/**
 * OBSERVER — тыңдаушы №3 (US-12): тапсырыс төленгенде фермерлердің сату статистикасын жинайды.
 *
 * Төлем сервисі (CheckoutService) статистика туралы ештеңе білмейді — тек «төленді» деп жариялайды.
 * Қалдық (StockListener), хабарлама (OrderNotificationListener) және статистика — бір оқиғаның
 * үш тәуелсіз тыңдаушысы. Біреуін алып тастау немесе жаңасын қосу басқаларына әсер етпейді.
 */
@Component
public class SalesStatsListener {

    private final FarmerSalesRepository sales;

    public SalesStatsListener(EventBus eventBus, FarmerSalesRepository sales) {
        this.sales = sales;
        eventBus.subscribe(OrderPaidEvent.class, this::onOrderPaid);
    }

    void onOrderPaid(OrderPaidEvent event) {
        LocalDate day = LocalDate.now();
        for (SubOrderEntity subOrder : event.order().getSubOrders()) {
            Long farmerId = subOrder.getFarmer().getId();
            for (OrderItemEntity item : subOrder.getItems()) {
                FarmerSalesEntity row = sales.findByFarmerIdAndSaleDateAndProductName(farmerId, day, item.getProductName())
                        .orElseGet(() -> new FarmerSalesEntity(subOrder.getFarmer(), day, item.getProductName()));
                row.add(item.getQuantityKg(), item.getTotal());
                sales.save(row);
            }
        }
    }
}
