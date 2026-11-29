package kz.agromarket.orders.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import kz.agromarket.orders.application.CheckoutService;
import kz.agromarket.orders.application.DeliveryService;
import kz.agromarket.orders.web.OrderDtos.DeliveryResponse;
import kz.agromarket.orders.web.OrderDtos.OrderResponse;
import kz.agromarket.security.AuthUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US-10, US-14: курьер — жеткізу мәртебесі және қолма-қол төлем. Тек COURIER рөлі. */
@RestController
@RequestMapping("/api/courier")
@Tag(name = "Courier", description = "Курьер: жеткізу мәртебесі (US-14, State) және қолма-қол төлем (US-10)")
@SecurityRequirement(name = "bearerAuth")
public class CourierController {

    private final CheckoutService checkout;
    private final DeliveryService deliveries;

    public CourierController(CheckoutService checkout, DeliveryService deliveries) {
        this.checkout = checkout;
        this.deliveries = deliveries;
    }

    @GetMapping("/deliveries/available")
    @Operation(summary = "Алуға болатын тапсырыстар (әлі курьерсіз)")
    public List<DeliveryResponse> available() {
        return deliveries.available();
    }

    @GetMapping("/deliveries")
    @Operation(summary = "Маған тағайындалған тапсырыстар")
    public List<DeliveryResponse> mine(@AuthenticationPrincipal AuthUser user) {
        return deliveries.mine(user.id());
    }

    @PostMapping("/deliveries/{id}/take")
    @Operation(summary = "Тапсырысты алу: NEW → ASSIGNED")
    public DeliveryResponse take(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return deliveries.take(user.id(), id);
    }

    @PostMapping("/deliveries/{id}/pick-up")
    @Operation(summary = "Фермерден алдым: ASSIGNED → PICKED_UP")
    public DeliveryResponse pickUp(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return deliveries.pickUp(user.id(), id);
    }

    @PostMapping("/deliveries/{id}/deliver")
    @Operation(summary = "Жеткіздім: PICKED_UP → DELIVERED")
    public DeliveryResponse deliver(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return deliveries.deliver(user.id(), id);
    }

    @GetMapping("/orders")
    @Operation(summary = "Қолма-қол төлемді күтіп тұрған тапсырыстар")
    public List<OrderResponse> awaitingCash() {
        return checkout.awaitingCash();
    }

    @PostMapping("/orders/{id}/confirm-cash")
    @Operation(summary = "Қолма-қол төлем алынды: AWAITING_CASH → PAID")
    public OrderResponse confirmCash(@PathVariable Long id) {
        return checkout.confirmCash(id);
    }
}
