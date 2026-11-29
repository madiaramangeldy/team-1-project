package kz.agromarket.weather.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.agromarket.weather.WeatherService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Сыртқы API: өңірдің ауа райы (Open-Meteo). Токенсіз ашық. */
@RestController
@RequestMapping("/api/weather")
@Tag(name = "Weather", description = "Сыртқы API: Open-Meteo ауа райы, Adapter + қатені өңдеу")
public class WeatherController {

    private final WeatherService weather;

    public WeatherController(WeatherService weather) {
        this.weather = weather;
    }

    @GetMapping
    @Operation(summary = "Өңірдің 3 күндік болжамы және кеңестер (аяз, жауын-шашын)")
    public WeatherResponse forRegion(@RequestParam String region) {
        return weather.forRegion(region);
    }
}
