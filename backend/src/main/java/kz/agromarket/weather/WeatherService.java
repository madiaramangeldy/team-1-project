package kz.agromarket.weather;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import kz.agromarket.common.DomainException;
import kz.agromarket.weather.web.WeatherResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Сыртқы API интеграциясы: өңірдің 3 күндік ауа райы және фермерге кеңес (аяз, жауын-шашын).
 *
 * Қатені өңдеу:
 *  - сыртқы сервис жауап бермесе (timeout, 5xx, бұзық JSON) — біздің API құламайды, 200 + available=false;
 *  - бұрын алынған дерек болса, соны «ескі» (stale) белгісімен қайтарамыз;
 *  - жауаптар 1 сағат кэште сақталады — Open-Meteo-ға артық сұраныс жібермейміз.
 */
public class WeatherService {

    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);
    private static final Duration CACHE_TTL = Duration.ofHours(1);
    private static final int DAYS = 3;

    /** Өңір → координата (өңір орталығы) */
    private static final Map<String, double[]> REGIONS = Map.of(
            "Алматы", new double[] {43.24, 76.89},
            "Алматы облысы", new double[] {43.87, 77.07},
            "Астана", new double[] {51.17, 71.45},
            "Шымкент", new double[] {42.32, 69.59});

    private record Cached(List<DayForecast> days, Instant loadedAt) {
    }

    private final WeatherProvider provider;
    private final Clock clock;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public WeatherService(WeatherProvider provider, Clock clock) {
        this.provider = provider;
        this.clock = clock;
    }

    public WeatherResponse forRegion(String region) {
        double[] point = REGIONS.get(region);
        if (point == null) {
            throw new DomainException("NOT_FOUND", "«" + region + "» өңірі үшін ауа райы жоқ", 404);
        }
        Cached cached = cache.get(region);
        Instant now = clock.instant();
        if (cached != null && cached.loadedAt().plus(CACHE_TTL).isAfter(now)) {
            return WeatherResponse.ok(region, cached.days(), false, advice(cached.days()));
        }

        try {
            List<DayForecast> days = provider.dailyForecast(point[0], point[1], DAYS);
            cache.put(region, new Cached(days, now));
            return WeatherResponse.ok(region, days, false, advice(days));
        } catch (RuntimeException e) {
            log.warn("Weather API unavailable for {}: {}", region, e.getMessage());
            if (cached != null) {
                return WeatherResponse.ok(region, cached.days(), true, advice(cached.days()));
            }
            return WeatherResponse.unavailable(region);
        }
    }

    /** Фермер мен курьерге практикалық кеңестер */
    static List<String> advice(List<DayForecast> days) {
        List<String> tips = new ArrayList<>();
        days.stream().filter(DayForecast::frost).findFirst().ifPresent(d -> tips.add(
                "Аяз күтіледі (" + Math.round(d.tempMin()) + "°C, " + d.date() + "): өнімді жылы жерде сақтаңыз"));
        days.stream().filter(DayForecast::heavyPrecipitation).findFirst().ifPresent(d -> tips.add(
                "Жауын-шашын (" + d.precipitationMm() + " мм, " + d.date() + "): жеткізу кешігуі мүмкін"));
        if (tips.isEmpty()) {
            tips.add("Ауа райы жинау мен жеткізуге қолайлы");
        }
        return tips;
    }
}
