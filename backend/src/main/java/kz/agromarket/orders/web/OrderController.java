package kz.agromarket.orders.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import kz.agromarket.orders.application.CheckoutService;
import kz.agromarket.orders.web.OrderDtos.CheckoutRequest;
import kz.agromarket.orders.web.OrderDtos.OrderPreview;
import kz.agromarket.orders.web.OrderDtos.OrderResponse;
import kz.agromarket.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US-08, US-09, US-10: тапсырыс рәсімдеу және төлеу. Тек BUYER рөлі. */
@RestController
@RequestMapping("/api/orders")
@Tag(name = "Orders", description = "Тапсырыс (US-08–US-10): Chain, Decorator, Strategy, Factory, Adapter, Observer")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final CheckoutService checkout;

    public OrderController(CheckoutService checkout) {
        this.checkout = checkout;
    }

    @PostMapping("/preview")
    @Operation(summary = "Алдын ала есеп: тексерулер, жеңілдіктер, жеткізу құны (сақталмайды)")
    public OrderPreview preview(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody CheckoutRequest request) {
        return checkout.preview(user.id(), request);
    }

    @PostMapping
    @Operation(summary = "Тапсырысты рәсімдеу: себеттен тапсырыс жасалады, себет тазаланады")
    public ResponseEntity<OrderResponse> place(@AuthenticationPrincipal AuthUser user,
                                               @Valid @RequestBody CheckoutRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(checkout.place(user.id(), request));
    }

    @PostMapping("/{id}/pay")
    @Operation(summary = "Төлеу: CARD → PAID, CASH → AWAITING_CASH")
    public OrderResponse pay(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return checkout.pay(user.id(), id);
    }

    @GetMapping
    @Operation(summary = "Менің тапсырыстарым")
    public List<OrderResponse> mine(@AuthenticationPrincipal AuthUser user) {
        return checkout.myOrders(user.id());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Бір тапсырыс")
    public OrderResponse get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return checkout.get(user.id(), id);
    }
}
