package kz.agromarket.notifications.application;

import kz.agromarket.auth.VerificationStatus;
import kz.agromarket.auth.application.FarmerVerifiedEvent;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.common.EventBus;
import kz.agromarket.notifications.persistence.NotificationEntity;
import kz.agromarket.notifications.persistence.NotificationRepository;
import org.springframework.stereotype.Component;

/**
 * Observer — тыңдаушы (US-02): модерация нәтижесін фермерге хабарлайды.
 * AccountService хабарлама туралы ештеңе білмейді — тек оқиға жариялайды.
 */
@Component
public class FarmerVerificationListener {

    private final NotificationRepository notifications;

    public FarmerVerificationListener(EventBus eventBus, NotificationRepository notifications) {
        this.notifications = notifications;
        eventBus.subscribe(FarmerVerifiedEvent.class, this::onFarmerVerified);
    }

    void onFarmerVerified(FarmerVerifiedEvent event) {
        FarmerProfileEntity farmer = event.farmer();
        String text = farmer.getVerificationStatus() == VerificationStatus.APPROVED
                ? "Құжаттарыңыз расталды. Енді өнім қоса аласыз."
                : "Верификациядан өтпедіңіз. Себебі: " + farmer.getRejectReason();
        notifications.save(new NotificationEntity(farmer.getUser(), text));
    }
}
