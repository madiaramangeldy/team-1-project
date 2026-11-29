package kz.agromarket.weather.web;

import java.util.List;
import kz.agromarket.weather.DayForecast;

/**
 * available=false — сыртқы сервис қолжетімсіз (бет құламайды, тек хабар көрсетеді);
 * stale=true — соңғы сәтті жауап көрсетіліп тұр (жаңа дерек алынбады).
 */
public record WeatherResponse(String region, boolean available, boolean stale, String message,
                              List<DayForecast> days, List<String> advice) {

    public static WeatherResponse ok(String region, List<DayForecast> days, boolean stale, List<String> advice) {
        return new WeatherResponse(region, true, stale,
                stale ? "Ауа райы қызметі уақытша жауап бермеді — соңғы алынған болжам" : null, days, advice);
    }

    public static WeatherResponse unavailable(String region) {
        return new WeatherResponse(region, false, false, "Ауа райы қызметі уақытша қолжетімсіз", List.of(), List.of());
    }
}
