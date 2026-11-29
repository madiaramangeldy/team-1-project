package kz.agromarket.orders;

import kz.agromarket.common.DomainException;

/**
 * STATE паттерні (US-14) — ішкі тапсырыстың жеткізу мәртебесі.
 *
 * Әр мәртебе өзі қай мәртебеге ауыса алатынын біледі. Рұқсат етілмеген әрекет
 * (мысалы, курьер алмаған тапсырысты «жеткізілді» деу) — 409 қатесі.
 *
 *   NEW ──курьер алды──▶ ASSIGNED ──фермерден алды──▶ PICKED_UP ──жеткізді──▶ DELIVERED
 *   NEW ──өзі алып кетті (фермер берді)──────────────────────────────────────▶ DELIVERED
 *
 * if/switch-тің орнына: әр enum мәні тек өзіне рұқсат етілген әдістерді қайта анықтайды.
 * Жаңа мәртебе қосу — бір жаңа мән, басқа кодты өзгерту керек емес.
 */
public enum DeliveryStatus {

    NEW {
        @Override
        public DeliveryStatus assign() {
            return ASSIGNED;
        }

        @Override
        public DeliveryStatus handOver() {
            return DELIVERED;
        }
    },

    ASSIGNED {
        @Override
        public DeliveryStatus pickUp() {
            return PICKED_UP;
        }
    },

    PICKED_UP {
        @Override
        public DeliveryStatus deliver() {
            return DELIVERED;
        }
    },

    DELIVERED;

    /** Курьер тапсырысты өзіне алады */
    public DeliveryStatus assign() {
        throw invalid("курьер тағайындау");
    }

    /** Курьер өнімді фермерден алды */
    public DeliveryStatus pickUp() {
        throw invalid("фермерден алу");
    }

    /** Курьер сатып алушыға жеткізді */
    public DeliveryStatus deliver() {
        throw invalid("жеткізу");
    }

    /** Өзі алып кету: фермер өнімді сатып алушыға қолма-қол берді */
    public DeliveryStatus handOver() {
        throw invalid("сатып алушыға беру");
    }

    private DomainException invalid(String action) {
        return new DomainException("INVALID_DELIVERY_STATUS",
                "«" + name() + "» мәртебесінде «" + action + "» әрекеті мүмкін емес", 409);
    }
}
