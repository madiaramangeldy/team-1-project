package kz.agromarket.weather;

import java.util.List;

/**
 * Ауа райы көзі — сервис тек осы интерфейсті біледі (ADAPTER паттернінің мақсатты интерфейсі).
 * Қазір оны OpenMeteoAdapter жүзеге асырады; ертең басқа провайдерге ауыссақ — жаңа адаптер жазамыз.
 */
public interface WeatherProvider {

    /** Координата бойынша бірнеше күннің болжамы. Қате болса — ерекше жағдай (exception) лақтырады. */
    List<DayForecast> dailyForecast(double latitude, double longitude, int days);
}
