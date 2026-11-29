package kz.agromarket;

import static kz.agromarket.JpaFixtures.approvedFarmer;
import static kz.agromarket.JpaFixtures.product;
import static kz.agromarket.JpaFixtures.user;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import kz.agromarket.analytics.application.SalesStatsListener;
import kz.agromarket.analytics.persistence.FarmerSalesEntity;
import kz.agromarket.analytics.persistence.FarmerSalesRepository;
import kz.agromarket.auth.Role;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.common.EventBus;
import kz.agromarket.delivery.DeliveryMethod;
import kz.agromarket.orders.application.FarmerOrdersService;
import kz.agromarket.orders.application.OrderPaidEvent;
import kz.agromarket.orders.persistence.OrderEntity;
import kz.agromarket.orders.persistence.OrderItemEntity;
import kz.agromarket.orders.persistence.SubOrderEntity;
import kz.agromarket.orders.web.OrderDtos.FarmerStats;
import kz.agromarket.payments.PaymentMethod;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** US-12: сату дашборды Observer арқылы жиналады */
@DisplayName("US-12. Сату дашборды (Observer)")
class SalesStatsTest {

    private final FarmerProfileEntity farmer = approvedFarmer(1, "Айдар", "Алматы облысы");

    private static FarmerSalesEntity row(FarmerProfileEntity farmer, LocalDate day, String product, int kg, int revenue) {
        FarmerSalesEntity row = new FarmerSalesEntity(farmer, day, product);
        row.add(BigDecimal.valueOf(kg), BigDecimal.valueOf(revenue));
        return row;
    }

    @Test
    @DisplayName("US-12: «төленді» оқиғасы → тыңдаушы әр өнімнің сатылымын жазады")
    void listenerRecordsSales() {
        FarmerSalesRepository sales = mock(FarmerSalesRepository.class);
        EventBus eventBus = new EventBus();
        new SalesStatsListener(eventBus, sales);

        OrderEntity order = new OrderEntity(user(1, "cafe@mail.kz", Role.BUYER), null, "Алматы",
                DeliveryMethod.PICKUP, BigDecimal.ZERO, PaymentMethod.CARD);
        SubOrderEntity sub = new SubOrderEntity(order, farmer);
        sub.addItem(new OrderItemEntity(sub, product(10, farmer, "Қызанақ", 600, 500), BigDecimal.TEN,
                BigDecimal.valueOf(6000), BigDecimal.valueOf(5400)));
        sub.addItem(new OrderItemEntity(sub, product(11, farmer, "Алма", 450, 300), BigDecimal.ONE,
                BigDecimal.valueOf(450), BigDecimal.valueOf(450)));
        order.addSubOrder(sub);

        eventBus.publish(new OrderPaidEvent(order)); // CheckoutService статистика туралы білмейді

        verify(sales, times(2)).save(any(FarmerSalesEntity.class));
    }

    @Test
    @DisplayName("US-12: сол күні сол өнім қайта сатылса, бар жолға қосылады")
    void sameDaySameProductAccumulates() {
        FarmerSalesEntity existing = row(farmer, LocalDate.now(), "Қызанақ", 5, 3000);
        FarmerSalesRepository sales = mock(FarmerSalesRepository.class);
        when(sales.findByFarmerIdAndSaleDateAndProductName(1L, LocalDate.now(), "Қызанақ"))
                .thenReturn(Optional.of(existing));
        EventBus eventBus = new EventBus();
        new SalesStatsListener(eventBus, sales);

        OrderEntity order = new OrderEntity(user(1, "cafe@mail.kz", Role.BUYER), null, "Алматы",
                DeliveryMethod.PICKUP, BigDecimal.ZERO, PaymentMethod.CARD);
        SubOrderEntity sub = new SubOrderEntity(order, farmer);
        sub.addItem(new OrderItemEntity(sub, product(10, farmer, "Қызанақ", 600, 500), BigDecimal.TEN,
                BigDecimal.valueOf(6000), BigDecimal.valueOf(6000)));
        order.addSubOrder(sub);
        eventBus.publish(new OrderPaidEvent(order));

        assertEquals(0, BigDecimal.valueOf(15).compareTo(existing.getSoldKg()));
        assertEquals(0, BigDecimal.valueOf(9000).compareTo(existing.getRevenue()));
        assertEquals(2, existing.getOrdersCount());
    }

    @Test
    @DisplayName("US-12: дашборд — топ өнімдер, жалпы түсім, 7 күн (сатылмаған күн 0)")
    void dashboard() {
        LocalDate today = LocalDate.of(2026, 11, 29);
        List<FarmerSalesEntity> rows = List.of(
                row(farmer, today.minusDays(1), "Қызанақ", 60, 30000),
                row(farmer, today, "Қызанақ", 10, 6000),
                row(farmer, today, "Бал", 2, 9000),
                row(farmer, today.minusDays(30), "Алма", 5, 2000)); // ескі — графикке кірмейді

        FarmerStats stats = FarmerOrdersService.build(3, rows, today);

        assertEquals(0, BigDecimal.valueOf(47000).compareTo(stats.revenue()));
        assertEquals("Қызанақ", stats.products().get(0).productName()); // ең көп түсім
        assertEquals(7, stats.lastWeek().size());
        assertEquals(0, BigDecimal.valueOf(15000).compareTo(stats.lastWeek().get(6).revenue()));
        assertEquals(0, BigDecimal.ZERO.compareTo(stats.lastWeek().get(0).revenue()));
    }
}
