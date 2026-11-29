package kz.agromarket.auth.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.agromarket.auth.application.AccountService;
import kz.agromarket.auth.web.AuthDtos.FarmerResponse;
import kz.agromarket.common.web.Files;
import kz.agromarket.security.AuthUser;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** US-01: фермер верификацияға құжат жүктейді. Тек FARMER рөлі. */
@RestController
@RequestMapping("/api/farmer")
@Tag(name = "Farmer", description = "Фермер кабинеті")
@SecurityRequirement(name = "bearerAuth")
public class FarmerProfileController {

    private final AccountService accounts;

    public FarmerProfileController(AccountService accounts) {
        this.accounts = accounts;
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Верификация құжатын жүктеу (PDF/JPG, 5 МБ-қа дейін) → модератор тексереді")
    public FarmerResponse uploadDocument(@AuthenticationPrincipal AuthUser user,
                                         @RequestParam("file") MultipartFile file) {
        return accounts.uploadDocument(user.id(), Files.upload(file));
    }
}
