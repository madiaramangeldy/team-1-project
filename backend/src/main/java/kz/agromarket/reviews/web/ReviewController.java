package kz.agromarket.reviews.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import kz.agromarket.reviews.application.ReviewService;
import kz.agromarket.reviews.web.ReviewDtos.FarmerPublicResponse;
import kz.agromarket.reviews.web.ReviewDtos.ReviewRequest;
import kz.agromarket.reviews.web.ReviewDtos.ReviewResponse;
import kz.agromarket.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** US-13: пікірлер. Қалдыру — тек BUYER; оқу — барлығына ашық. */
@RestController
@Tag(name = "Reviews", description = "Пікірлер және фермер рейтингі (US-13)")
public class ReviewController {

    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @PostMapping("/api/reviews")
    @Operation(summary = "Жеткізілген тапсырысқа пікір қалдыру (1–5 баға)")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<ReviewResponse> create(@AuthenticationPrincipal AuthUser user,
                                                 @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviews.create(user.id(), request));
    }

    @GetMapping("/api/farmers/{id}")
    @Operation(summary = "Фермердің ашық профилі: рейтинг, пікір саны")
    public FarmerPublicResponse farmer(@PathVariable Long id) {
        return reviews.farmer(id);
    }

    @GetMapping("/api/farmers/{id}/reviews")
    @Operation(summary = "Фермер туралы пікірлер")
    public List<ReviewResponse> ofFarmer(@PathVariable Long id) {
        return reviews.ofFarmer(id);
    }
}
