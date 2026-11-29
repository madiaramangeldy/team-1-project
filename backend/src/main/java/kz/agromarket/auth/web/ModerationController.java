package kz.agromarket.auth.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import kz.agromarket.auth.application.AccountService;
import kz.agromarket.auth.web.AuthDtos.FarmerResponse;
import kz.agromarket.auth.web.AuthDtos.RejectRequest;
import kz.agromarket.common.web.Files;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US-02: фермерлерді верификациялау. Тек MODERATOR рөлі (SecurityConfig). */
@RestController
@RequestMapping("/api/moderation/farmers")
@Tag(name = "Moderation", description = "Фермерлерді верификациялау (US-02), тек MODERATOR")
@SecurityRequirement(name = "bearerAuth")
public class ModerationController {

    private final AccountService accounts;

    public ModerationController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/pending")
    @Operation(summary = "Тексеруді күтіп тұрған фермерлер")
    public List<FarmerResponse> pending() {
        return accounts.pendingFarmers();
    }

    @GetMapping("/{id}/document")
    @Operation(summary = "Фермер жүктеген құжатты ашу")
    public ResponseEntity<InputStreamResource> document(@PathVariable Long id) {
        return Files.inline(accounts.document(id));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Фермерді растау (құжат жүктелген болуы керек)")
    public FarmerResponse approve(@PathVariable Long id) {
        return accounts.approve(id);
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Фермерден бас тарту (себебі міндетті)")
    public FarmerResponse reject(@PathVariable Long id, @Valid @RequestBody RejectRequest request) {
        return accounts.reject(id, request.reason());
    }
}
