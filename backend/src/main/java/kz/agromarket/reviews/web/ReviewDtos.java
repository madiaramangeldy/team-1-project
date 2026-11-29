package kz.agromarket.reviews.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.reviews.persistence.ReviewEntity;

/** Reviews API-дің DTO-лары (US-13) */
public final class ReviewDtos {

    private ReviewDtos() {
    }

    public record ReviewRequest(
            @NotNull(message = "subOrderId міндетті") Long subOrderId,
            @NotNull(message = "Баға міндетті") @Min(value = 1, message = "Баға 1-ден 5-ке дейін")
            @Max(value = 5, message = "Баға 1-ден 5-ке дейін") Integer rating,
            @Size(max = 1000, message = "Пікір 1000 таңбадан аспауы керек") String comment) {
    }

    public record ReviewResponse(Long id, int rating, String comment, String buyerName, String farmName,
                                 LocalDateTime createdAt) {

        public static ReviewResponse of(ReviewEntity r) {
            return new ReviewResponse(r.getId(), r.getRating(), r.getComment(), r.getBuyer().getName(),
                    r.getFarmer().getFarmName(), r.getCreatedAt());
        }
    }

    /** Фермердің ашық профилі (өнім бетінде көрсетіледі) */
    public record FarmerPublicResponse(Long id, String farmName, String region, BigDecimal rating, int reviewsCount) {

        public static FarmerPublicResponse of(FarmerProfileEntity f, int reviewsCount) {
            return new FarmerPublicResponse(f.getId(), f.getFarmName(), f.getRegion().getName(), f.getRating(),
                    reviewsCount);
        }
    }
}
