package kz.agromarket.orders.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import kz.agromarket.analytics.persistence.FarmerSalesEntity;
import kz.agromarket.analytics.persistence.FarmerSalesRepository;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.auth.persistence.FarmerProfileRepository;
import kz.agromarket.common.DomainException;
import kz.agromarket.orders.Order;
import kz.agromarket.orders.persistence.SubOrderRepository;
import kz.agromarket.orders.web.OrderDtos.DaySales;
import kz.agromarket.orders.web.OrderDtos.FarmerOrderResponse;
import kz.agromarket.orders.web.OrderDtos.FarmerStats;
import kz.agromarket.orders.web.OrderDtos.ProductSalesLine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-11, US-12: фермер кабинеті — келген тапсырыстар және сату дашборды.
 * Дашборд деректерін SalesStatsListener (Observer) жинайды, мұнда тек оқимыз.
 */
@Service
@Transactional(readOnly = true)
public class FarmerOrdersService {

    /** Фермерге тек төленген немесе қолма-қол күтілетін тапсырыстар көрінеді */
    private static final List<Order.Status> VISIBLE = List.of(Order.Status.PAID, Order.Status.AWAITING_CASH);

    private final FarmerProfileRepository farmers;
    private final SubOrderRepository subOrders;
    private final FarmerSalesRepository sales;

    public FarmerOrdersService(FarmerProfileRepository farmers, SubOrderRepository subOrders,
                               FarmerSalesRepository sales) {
        this.farmers = farmers;
        this.subOrders = subOrders;
        this.sales = sales;
    }

    public List<FarmerOrderResponse> orders(Long userId) {
        return subOrders.findByFarmerIdAndOrderStatusInOrderByIdDesc(farmer(userId).getId(), VISIBLE).stream()
                .map(FarmerOrderResponse::of)
                .toList();
    }

    public FarmerStats stats(Long userId) {
        Long farmerId = farmer(userId).getId();
        long paidOrders = subOrders.findByFarmerIdAndOrderStatusInOrderByIdDesc(
                farmerId, List.of(Order.Status.PAID)).size();
        return build(paidOrders, sales.findByFarmerIdOrderBySaleDate(farmerId), LocalDate.now());
    }

    /** Жиналған жолдардан дашборд: жалпы сандар, топ өнімдер, соңғы 7 күн */
    public static FarmerStats build(long paidOrders, List<FarmerSalesEntity> rows, LocalDate today) {
        Map<String, List<FarmerSalesEntity>> byProduct = rows.stream()
                .collect(Collectors.groupingBy(FarmerSalesEntity::getProductName));
        List<ProductSalesLine> products = byProduct.entrySet().stream()
                .map(e -> new ProductSalesLine(e.getKey(),
                        sum(e.getValue(), FarmerSalesEntity::getSoldKg), sum(e.getValue(), FarmerSalesEntity::getRevenue)))
                .sorted(Comparator.comparing(ProductSalesLine::revenue).reversed())
                .toList();

        Map<LocalDate, BigDecimal> byDay = rows.stream().collect(Collectors.groupingBy(FarmerSalesEntity::getSaleDate,
                Collectors.reducing(BigDecimal.ZERO, FarmerSalesEntity::getRevenue, BigDecimal::add)));
        List<DaySales> week = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            week.add(new DaySales(day, byDay.getOrDefault(day, BigDecimal.ZERO)));
        }

        return new FarmerStats(paidOrders, sum(rows, FarmerSalesEntity::getSoldKg),
                sum(rows, FarmerSalesEntity::getRevenue), products, week);
    }

    private static BigDecimal sum(List<FarmerSalesEntity> rows,
                                  Function<FarmerSalesEntity, BigDecimal> field) {
        return rows.stream().map(field).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private FarmerProfileEntity farmer(Long userId) {
        return farmers.findByUserId(userId)
                .orElseThrow(() -> new DomainException("NOT_FOUND", "Фермер профилі табылмады", 404));
    }
}
