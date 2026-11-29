package kz.agromarket.analytics.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import kz.agromarket.auth.persistence.FarmerProfileEntity;

/** US-12. `farmer_sales` — фермердің бір күндегі бір өнім бойынша сатылымы (V3 миграциясы) */
@Entity
@Table(name = "farmer_sales")
public class FarmerSalesEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false)
    private FarmerProfileEntity farmer;

    @Column(name = "sale_date", nullable = false)
    private LocalDate saleDate;

    @Column(name = "product_name", nullable = false, length = 150)
    private String productName;

    @Column(name = "sold_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal soldKg = BigDecimal.ZERO;

    @Column(name = "revenue", nullable = false, precision = 14, scale = 2)
    private BigDecimal revenue = BigDecimal.ZERO;

    @Column(name = "orders_count", nullable = false)
    private int ordersCount;

    protected FarmerSalesEntity() {
        // JPA үшін
    }

    public FarmerSalesEntity(FarmerProfileEntity farmer, LocalDate saleDate, String productName) {
        this.farmer = farmer;
        this.saleDate = saleDate;
        this.productName = productName;
    }

    /** Тағы бір сатылымды жиынтыққа қосу */
    public void add(BigDecimal kg, BigDecimal amount) {
        this.soldKg = soldKg.add(kg);
        this.revenue = revenue.add(amount);
        this.ordersCount++;
    }

    public Long getId() { return id; }
    public FarmerProfileEntity getFarmer() { return farmer; }
    public LocalDate getSaleDate() { return saleDate; }
    public String getProductName() { return productName; }
    public BigDecimal getSoldKg() { return soldKg; }
    public BigDecimal getRevenue() { return revenue; }
    public int getOrdersCount() { return ordersCount; }
}
