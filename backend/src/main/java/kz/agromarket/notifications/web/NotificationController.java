package kz.agromarket.notifications.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDateTime;
import java.util.List;
import kz.agromarket.notifications.application.UserNotificationService;
import kz.agromarket.notifications.persistence.NotificationEntity;
import kz.agromarket.security.AuthUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US-11: хабарламалар. Кез келген жүйеге кірген пайдаланушы. */
@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "Хабарламалар (US-11): Observer нәтижесі")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final UserNotificationService notifications;

    public NotificationController(UserNotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    @Operation(summary = "Менің хабарламаларым (жаңалары бірінші)")
    public List<NotificationResponse> mine(@AuthenticationPrincipal AuthUser user) {
        return notifications.mine(user.id());
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Оқылды деп белгілеу")
    public NotificationResponse markRead(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return notifications.markRead(user.id(), id);
    }

    public record NotificationResponse(Long id, String text, boolean read, LocalDateTime createdAt) {

        public static NotificationResponse of(NotificationEntity n) {
            return new NotificationResponse(n.getId(), n.getText(), n.isRead(), n.getCreatedAt());
        }
    }
}
