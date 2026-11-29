package kz.agromarket;

import static kz.agromarket.JpaFixtures.approvedFarmer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.catalog.persistence.CategoryEntity;
import kz.agromarket.catalog.persistence.ProductEntity;
import kz.agromarket.common.DomainException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** US-03: өнім Builder арқылы жасалады — дұрыс емес өнім мүлде жасалмайды */
@DisplayName("US-03. Өнімді Builder арқылы құру")
class ProductBuilderTest {

    private final FarmerProfileEntity farmer = approvedFarmer(1, "Айдар", "Алматы облысы");
    private final CategoryEntity vegetables = new CategoryEntity("Көкөніс");

    @Test
    @DisplayName("US-03: міндетті өрістер жеткілікті, өңір берілмесе — фермердің өңірі")
    void minimalProduct() {
        ProductEntity product = ProductEntity.builder(farmer, " Қызанақ ")
                .category(vegetables).price(600).stock(500)
                .build();

        assertEquals("Қызанақ", product.getName());
        assertEquals(farmer.getRegion(), product.getRegion());
        assertEquals(0, BigDecimal.ZERO.compareTo(product.getWholesaleDiscountPercent()));
        assertNull(product.seasonalOffer());
    }

    @Test
    @DisplayName("US-06, US-07: қосымша өрістер — көтерме және маусымдық жеңілдік")
    void optionalDiscounts() {
        ProductEntity product = ProductEntity.builder(farmer, "Қызанақ")
                .category(vegetables).price(600).stock(500).organic(true)
                .wholesaleDiscount(10)
                .seasonalDiscount(BigDecimal.valueOf(5), LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31))
                .build();

        assertTrue(product.isOrganic());
        assertEquals(10.0, product.wholesalePercent());
        assertNotNull(product.seasonalOffer());
    }

    @Test
    @DisplayName("US-03: build() дұрыс емес өнімді тоқтатады")
    void invalidProductsRejected() {
        assertThrows(DomainException.class, () -> ProductEntity.builder(farmer, "Қызанақ").price(600).build());
        assertThrows(DomainException.class,
                () -> ProductEntity.builder(farmer, "Қызанақ").category(vegetables).price(0).build());
        assertThrows(DomainException.class,
                () -> ProductEntity.builder(farmer, "Қызанақ").category(vegetables).price(600)
                        .wholesaleDiscount(150).build());
        assertThrows(DomainException.class,
                () -> ProductEntity.builder(farmer, "Қызанақ").category(vegetables).price(600)
                        .seasonalDiscount(BigDecimal.TEN, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 11, 1))
                        .build());
    }
}
