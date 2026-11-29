package kz.agromarket.payments.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import kz.agromarket.orders.persistence.OrderEntity;
import kz.agromarket.payments.PaymentGateway;

/**
 * US-10. `payments` кестесі (1 : 1 — бір тапсырысқа бір төлем жазбасы).
 * Карта қатесінен кейін қайта төлегенде жаңа жол емес, осы жазба жаңартылады.
 */
@Entity
@Table(name = "payments")
public class PaymentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private OrderEntity order;

    /** stripe немесе cash — Adapter-дің provider() мәні */
    @Column(name = "provider", nullable = false, length = 20)
    private String provider;

    @Column(name = "transaction_id", nullable = false, length = 100)
    private String transactionId;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PaymentGateway.Status status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected PaymentEntity() {
        // JPA үшін
    }

    public PaymentEntity(OrderEntity order) {
        this.order = order;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /** Провайдердің жауабын жазу (Adapter арқылы бірыңғай PaymentResult) */
    public void record(PaymentGateway.PaymentResult result, BigDecimal amount) {
        this.provider = result.provider();
        this.transactionId = result.transactionId();
        this.amount = amount;
        this.status = result.status();
    }

    public void confirm() {
        this.status = PaymentGateway.Status.PAID;
    }

    public Long getId() { return id; }
    public OrderEntity getOrder() { return order; }
    public String getProvider() { return provider; }
    public String getTransactionId() { return transactionId; }
    public BigDecimal getAmount() { return amount; }
    public PaymentGateway.Status getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
