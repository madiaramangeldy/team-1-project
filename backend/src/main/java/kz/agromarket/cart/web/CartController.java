package kz.agromarket.cart.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.agromarket.cart.application.ShoppingCartService;
import kz.agromarket.cart.web.CartDtos.AddItemRequest;
import kz.agromarket.cart.web.CartDtos.CartResponse;
import kz.agromarket.cart.web.CartDtos.QuantityRequest;
import kz.agromarket.security.AuthUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US-05: сатып алушының себеті. Тек BUYER рөлі (SecurityConfig). */
@RestController
@RequestMapping("/api/cart")
@Tag(name = "Cart", description = "Себет (US-05, US-06): бағаны Decorator есептейді")
@SecurityRequirement(name = "bearerAuth")
public class CartController {

    private final ShoppingCartService cart;

    public CartController(ShoppingCartService cart) {
        this.cart = cart;
    }

    @GetMapping
    @Operation(summary = "Себетті көру: әр жолдың жеңілдіктері және жалпы сома")
    public CartResponse view(@AuthenticationPrincipal AuthUser user) {
        return cart.view(user.id());
    }

    @PostMapping("/items")
    @Operation(summary = "Өнімді себетке қосу (бар болса, салмақ қосылады)")
    public CartResponse add(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody AddItemRequest request) {
        return cart.add(user.id(), request.productId(), request.quantityKg());
    }

    @PutMapping("/items/{productId}")
    @Operation(summary = "Салмақты өзгерту")
    public CartResponse setQuantity(@AuthenticationPrincipal AuthUser user, @PathVariable Long productId,
                                    @Valid @RequestBody QuantityRequest request) {
        return cart.setQuantity(user.id(), productId, request.quantityKg());
    }

    @DeleteMapping("/items/{productId}")
    @Operation(summary = "Өнімді себеттен алып тастау")
    public CartResponse remove(@AuthenticationPrincipal AuthUser user, @PathVariable Long productId) {
        return cart.remove(user.id(), productId);
    }

    @DeleteMapping
    @Operation(summary = "Себетті тазалау")
    public ResponseEntity<Void> clear(@AuthenticationPrincipal AuthUser user) {
        cart.clear(user.id());
        return ResponseEntity.noContent().build();
    }
}
