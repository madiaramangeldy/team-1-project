package kz.agromarket.orders.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import kz.agromarket.orders.application.DeliveryService;
import kz.agromarket.orders.application.FarmerOrdersService;
import kz.agromarket.orders.web.OrderDtos.DeliveryResponse;
import kz.agromarket.orders.web.OrderDtos.FarmerOrderResponse;
import kz.agromarket.orders.web.OrderDtos.FarmerStats;
import kz.agromarket.security.AuthUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US-11, US-12: фермер кабинеті. Тек FARMER рөлі. */
@RestController
@RequestMapping("/api/farmer")
@Tag(name = "Farmer", description = "Фермер кабинеті: тапсырыстар (US-11) және статистика (US-12)")
@SecurityRequirement(name = "bearerAuth")
public class FarmerController {

    private final FarmerOrdersService farmerOrders;
    private final DeliveryService deliveries;

    public FarmerController(FarmerOrdersService farmerOrders, DeliveryService deliveries) {
        this.farmerOrders = farmerOrders;
        this.deliveries = deliveries;
    }

    @PostMapping("/orders/{subOrderId}/hand-over")
    @Operation(summary = "Өзі алып кету: өнімді сатып алушыға бердім (NEW → DELIVERED)")
    public DeliveryResponse handOver(@AuthenticationPrincipal AuthUser user, @PathVariable Long subOrderId) {
        return deliveries.handOver(user.id(), subOrderId);
    }

    @GetMapping("/orders")
    @Operation(summary = "Маған келген тапсырыстар (тек менің өнімдерім)")
    public List<FarmerOrderResponse> orders(@AuthenticationPrincipal AuthUser user) {
        return farmerOrders.orders(user.id());
    }

    @GetMapping("/stats")
    @Operation(summary = "Сату статистикасы: түсім, сатылған кг, өнімдер бойынша")
    public FarmerStats stats(@AuthenticationPrincipal AuthUser user) {
        return farmerOrders.stats(user.id());
    }
}
