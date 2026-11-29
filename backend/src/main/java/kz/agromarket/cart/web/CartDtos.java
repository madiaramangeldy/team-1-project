package kz.agromarket.cart.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import kz.agromarket.pricing.PriceComponent;

/** Cart API-дің DTO-лары (US-05) */
public final class CartDtos {

    private CartDtos() {
    }

    /** POST /api/cart/items — себетке қосу */
    public record AddItemRequest(
            @NotNull(message = "productId міндетті") Long productId,
            @NotNull(message = "Салмақ міндетті")
            @Positive(message = "Салмақ 0-ден үлкен болуы керек") BigDecimal quantityKg) {
    }

    /** PUT /api/cart/items/{productId} — салмақты өзгерту */
    public record QuantityRequest(
            @NotNull(message = "Салмақ міндетті")
            @Positive(message = "Салмақ 0-ден үлкен болуы керек") BigDecimal quantityKg) {
    }

    /**
     * Себеттің бір жолы.
     * basePrice — жеңілдіксіз баға, total — Decorator есептеген соңғы баға, discounts — қандай жеңілдік қолданылды.
     */
    public record CartLine(Long productId, String productName, String category, String photoUrl, String farmName,
                           BigDecimal pricePerKg,
                           BigDecimal quantityKg, BigDecimal basePrice, BigDecimal total,
                           List<PriceComponent.Discount> discounts) {
    }

    public record CartResponse(List<CartLine> lines, BigDecimal totalWeightKg, BigDecimal total) {
    }
}
