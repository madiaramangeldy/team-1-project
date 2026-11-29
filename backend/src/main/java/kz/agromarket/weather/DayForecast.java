package kz.agromarket.weather;

import java.time.LocalDate;

/** Бір күннің болжамы — біздің ішкі модель (сыртқы API-дің форматы емес) */
public record DayForecast(LocalDate date, double tempMin, double tempMax, double precipitationMm) {

    /** Аяз: түнгі температура 0°C-тан төмен — көкөніс пен жеміс тоңуы мүмкін */
    public boolean frost() {
        return tempMin < 0;
    }

    /** Жауын-шашын 2 мм-ден көп — жол нашар, жеткізу кешігуі мүмкін */
    public boolean heavyPrecipitation() {
        return precipitationMm >= 2;
    }
}
