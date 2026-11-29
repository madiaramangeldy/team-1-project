package kz.agromarket.orders.persistence;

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
import kz.agromarket.catalog.persistence.ProductEntity;

/**
 * `order_items` кестесі — тапсырыстағы бір өнім.
 * Атауы мен бағасы тапсырыс сәтіндегі күйінде көшіріледі (snapshot):
 * фермер кейін бағаны өзгертсе де, ескі чек өзгермеуі керек.
 */
@Entity
@Table(name = "order_items")
public class OrderItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sub_order_id", nullable = false)
    private SubOrderEntity subOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductEntity product;

    @Column(name = "product_name", nullable = false, length = 150)
    private String productName;

    @Column(name = "quantity_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal quantityKg;

    /** Жеңілдікке дейінгі баға: 1 кг бағасы × салмақ */
    @Column(name = "base_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal basePrice;

    /** Барлық жеңілдіктерден кейінгі соңғы баға (Decorator нәтижесі) */
    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    protected OrderItemEntity() {
        // JPA үшін
    }

    public OrderItemEntity(SubOrderEntity subOrder, ProductEntity product, BigDecimal quantityKg,
                           BigDecimal basePrice, BigDecimal total) {
        this.subOrder = subOrder;
        this.product = product;
        this.productName = product.getName();
        this.quantityKg = quantityKg;
        this.basePrice = basePrice;
        this.total = total;
    }

    public Long getId() { return id; }
    public SubOrderEntity getSubOrder() { return subOrder; }
    public ProductEntity getProduct() { return product; }
    public String getProductName() { return productName; }
    public BigDecimal getQuantityKg() { return quantityKg; }
    public BigDecimal getBasePrice() { return basePrice; }
    public BigDecimal getTotal() { return total; }
}
