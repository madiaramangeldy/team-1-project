package kz.agromarket.pricing.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import kz.agromarket.pricing.PromoCode;

/** US-07. `promo_codes` кестесі (V2 миграциясында AGRO10, WELCOME5, OLD5 бар) */
@Entity
@Table(name = "promo_codes")
public class PromoCodeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 30)
    private String code;

    @Column(name = "percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal percent;

    @Column(name = "valid_until", nullable = false)
    private LocalDate validUntil;

    protected PromoCodeEntity() {
        // JPA үшін
    }

    public PromoCodeEntity(String code, BigDecimal percent, LocalDate validUntil) {
        this.code = code.toUpperCase();
        this.percent = percent;
        this.validUntil = validUntil;
    }

    public boolean isExpired(LocalDate today) {
        return today.isAfter(validUntil);
    }

    /** Декораторға (PromoCodeDiscount) берілетін домендік объект */
    public PromoCode toDomain() {
        return new PromoCode(code, percent.doubleValue(), validUntil);
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public BigDecimal getPercent() { return percent; }
    public LocalDate getValidUntil() { return validUntil; }
}
