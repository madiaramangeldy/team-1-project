package kz.agromarket.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Сыртқы API: Open-Meteo жауап бермесе, біздің API құламайды (тестте мекенжай әдейі қолжетімсіз) */
@DisplayName("Integration · Сыртқы API (ауа райы) — қатені өңдеу")
class WeatherIntegrationTest extends IntegrationTestBase {

    @Test
    @DisplayName("Сыртқы сервис қолжетімсіз — 200 және available=false, түсінікті хабар")
    void externalApiDownIsHandled() throws Exception {
        JsonNode weather = call(get("/api/weather").param("region", "Алматы"), null, null, 200);

        assertFalse(weather.get("available").asBoolean());
        assertEquals("Ауа райы қызметі уақытша қолжетімсіз", weather.get("message").asText());
    }

    @Test
    @DisplayName("Белгісіз өңір — 404")
    void unknownRegion() throws Exception {
        call(get("/api/weather").param("region", "Марс"), null, null, 404);
    }
}
