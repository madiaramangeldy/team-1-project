package kz.agromarket.weather;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * ADAPTER: Open-Meteo сыртқы API-ы → біздің WeatherProvider интерфейсіміз.
 *
 * Open-Meteo (https://open-meteo.com) — тегін, кілтсіз ауа райы API-ы.
 * Ол деректерді «бағандармен» қайтарады: daily.time[], daily.temperature_2m_max[] ...
 * Адаптер оларды біздің DayForecast жолдарына айналдырады — сервис бөтен форматты көрмейді.
 */
public class OpenMeteoAdapter implements WeatherProvider {

    private final RestClient client;

    public OpenMeteoAdapter(String baseUrl, int timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs); // сыртқы сервис жауап бермесе, біздің API ілініп қалмауы керек
        factory.setReadTimeout(timeoutMs);
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public List<DayForecast> dailyForecast(double latitude, double longitude, int days) {
        OpenMeteoResponse response = client.get()
                .uri(uri -> uri.path("/v1/forecast")
                        .queryParam("latitude", latitude)
                        .queryParam("longitude", longitude)
                        .queryParam("daily", "temperature_2m_max,temperature_2m_min,precipitation_sum")
                        .queryParam("timezone", "Asia/Almaty")
                        .queryParam("forecast_days", days)
                        .build())
                .retrieve()
                .body(OpenMeteoResponse.class);
        return toForecast(response);
    }

    /** Open-Meteo форматы → біздің модель. Жауап толық болмаса — қате (сервис оны өңдейді). */
    public static List<DayForecast> toForecast(OpenMeteoResponse response) {
        if (response == null || response.daily() == null || response.daily().time() == null) {
            throw new IllegalStateException("Open-Meteo: daily блогы жоқ");
        }
        Daily d = response.daily();
        List<DayForecast> days = new ArrayList<>();
        for (int i = 0; i < d.time().size(); i++) {
            days.add(new DayForecast(LocalDate.parse(d.time().get(i)), value(d.tempMin(), i), value(d.tempMax(), i),
                    value(d.precipitation(), i)));
        }
        return days;
    }

    private static double value(List<Double> column, int index) {
        if (column == null || column.size() <= index || column.get(index) == null) {
            throw new IllegalStateException("Open-Meteo: деректер толық емес");
        }
        return column.get(index);
    }

    /** Open-Meteo JSON жауабының бізге керек бөлігі (қалған өрістер елеусіз қалады) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OpenMeteoResponse(Daily daily) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Daily(List<String> time,
                 @JsonProperty("temperature_2m_max") List<Double> tempMax,
                 @JsonProperty("temperature_2m_min") List<Double> tempMin,
                 @JsonProperty("precipitation_sum") List<Double> precipitation) {
    }
}
