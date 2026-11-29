package kz.agromarket.notifications.application;

import java.util.List;
import kz.agromarket.common.DomainException;
import kz.agromarket.notifications.persistence.NotificationEntity;
import kz.agromarket.notifications.persistence.NotificationRepository;
import kz.agromarket.notifications.web.NotificationController.NotificationResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US-11: пайдаланушы өз хабарламаларын көреді және оқылды деп белгілейді */
@Service
@Transactional
public class UserNotificationService {

    private final NotificationRepository notifications;

    public UserNotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> mine(Long userId) {
        return notifications.findByUserIdOrderByIdDesc(userId).stream().map(NotificationResponse::of).toList();
    }

    public NotificationResponse markRead(Long userId, Long notificationId) {
        NotificationEntity notification = notifications.findById(notificationId)
                .filter(n -> n.getUser().getId().equals(userId))
                .orElseThrow(() -> new DomainException("NOT_FOUND", "Хабарлама табылмады", 404));
        notification.markRead();
        return NotificationResponse.of(notification);
    }
}
