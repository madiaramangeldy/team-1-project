package kz.agromarket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import kz.agromarket.common.DomainException;
import kz.agromarket.weather.DayForecast;
import kz.agromarket.weather.OpenMeteoAdapter;
import kz.agromarket.weather.WeatherProvider;
import kz.agromarket.weather.WeatherService;
import kz.agromarket.weather.web.WeatherResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Сыртқы API: Adapter, кэш және қатені өңдеу — нақты желісіз (провайдер ауыстырылған) */
@DisplayName("Сыртқы API: ауа райы")
class WeatherServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 30);

    /** Тесттік провайдер: шақыру санын есептейді, керек кезде «құлайды» */
    private static final class FakeProvider implements WeatherProvider {
        int calls;
        boolean down;

        @Override
        public List<DayForecast> dailyForecast(double latitude, double longitude, int days) {
            calls++;
            if (down) {
                throw new IllegalStateException("timeout");
            }
            return List.of(new DayForecast(DAY, -7, 2, 0), new DayForecast(DAY.plusDays(1), 1, 6, 5.5));
        }
    }

    private static final class MovableClock extends Clock {
        Instant now = Instant.parse("2026-11-29T08:00:00Z");

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }

    private final FakeProvider provider = new FakeProvider();
    private final MovableClock clock = new MovableClock();
    private final WeatherService service = new WeatherService(provider, clock);

    @Test
    @DisplayName("Болжам және кеңес: аяз бен жауын-шашын туралы ескерту")
    void forecastWithAdvice() {
        WeatherResponse weather = service.forRegion("Алматы");

        assertTrue(weather.available());
        assertEquals(2, weather.days().size());
        assertEquals(2, weather.advice().size());
        assertTrue(weather.advice().get(0).startsWith("Аяз"));
    }

    @Test
    @DisplayName("Кэш: 1 сағат ішінде сыртқы API қайта шақырылмайды")
    void cachedForOneHour() {
        service.forRegion("Астана");
        service.forRegion("Астана");
        assertEquals(1, provider.calls);

        clock.now = clock.now.plus(Duration.ofMinutes(61));
        service.forRegion("Астана");
        assertEquals(2, provider.calls);
    }

    @Test
    @DisplayName("Сыртқы API құлады, бұрынғы дерек бар — ескі болжам stale белгісімен")
    void staleDataWhenApiDown() {
        service.forRegion("Шымкент");
        provider.down = true;
        clock.now = clock.now.plus(Duration.ofHours(2));

        WeatherResponse weather = service.forRegion("Шымкент");
        assertTrue(weather.available());
        assertTrue(weather.stale());
    }

    @Test
    @DisplayName("Сыртқы API құлады, дерек жоқ — available=false, қате лақтырылмайды")
    void unavailableWithoutCache() {
        provider.down = true;
        WeatherResponse weather = service.forRegion("Алматы облысы");

        assertFalse(weather.available());
        assertTrue(weather.days().isEmpty());
    }

    @Test
    @DisplayName("Белгісіз өңір — 404")
    void unknownRegion() {
        DomainException e = assertThrows(DomainException.class, () -> service.forRegion("Марс"));
        assertEquals(404, e.getStatus());
    }

    @Test
    @DisplayName("Adapter: Open-Meteo бағандары → біздің DayForecast жолдары; толық емес жауап — қате")
    void adapterMapsOpenMeteoFormat() {
        var daily = new OpenMeteoAdapter.Daily(List.of("2026-11-30", "2026-12-01"),
                List.of(2.0, 6.0), List.of(-7.0, 1.0), List.of(0.0, 5.5));
        List<DayForecast> days = OpenMeteoAdapter.toForecast(new OpenMeteoAdapter.OpenMeteoResponse(daily));

        assertEquals(DAY, days.get(0).date());
        assertTrue(days.get(0).frost());
        assertTrue(days.get(1).heavyPrecipitation());

        List<Double> broken = new ArrayList<>();
        var partial = new OpenMeteoAdapter.Daily(List.of("2026-11-30"), broken, broken, broken);
        assertThrows(IllegalStateException.class,
                () -> OpenMeteoAdapter.toForecast(new OpenMeteoAdapter.OpenMeteoResponse(partial)));
    }
}
