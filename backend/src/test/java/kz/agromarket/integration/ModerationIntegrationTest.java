package kz.agromarket.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

/** US-01, US-02: фермер құжаты (Adapter → файл қоймасы) және модерация (Observer → хабарлама) */
@DisplayName("Integration · US-01, US-02 Верификация")
class ModerationIntegrationTest extends IntegrationTestBase {

    @Test
    @DisplayName("Құжатсыз растау — 409; құжат жүктелгеннен кейін растау — 200 және фермерге хабарлама")
    void approveFlow() throws Exception {
        String email = "farmer-" + UUID.randomUUID() + "@test.kz";
        call(post("/api/auth/register"), null, Map.of("email", email, "password", DEMO_PASSWORD,
                "name", "Тест фермер", "role", "FARMER", "regionId", 1, "farmName", "Тест фермасы"), 201);
        String farmer = login(email, DEMO_PASSWORD);
        String admin = loginDemo("admin@agromarket.kz");

        long profileId = pendingId(admin, email);
        JsonNode noDocument = call(post("/api/moderation/farmers/" + profileId + "/approve"), admin, null, 409);
        assertEquals("NO_DOCUMENT", noDocument.get("code").asText());

        MockMultipartFile pdf = new MockMultipartFile("file", "diploma.pdf", "application/pdf",
                "%PDF-1.4 test".getBytes(StandardCharsets.UTF_8));
        JsonNode uploaded = call(multipart("/api/farmer/documents").file(pdf), farmer, null, 200);
        assertNotNull(uploaded.get("documentUrl").asText());

        JsonNode approved = call(post("/api/moderation/farmers/" + profileId + "/approve"), admin, null, 200);
        assertEquals("APPROVED", approved.get("status").asText());

        JsonNode notifications = call(get("/api/notifications"), farmer, null, 200);
        assertTrue(notifications.get(0).get("text").asText().contains("расталды"));
    }

    @Test
    @DisplayName("Модерацияны басқа рөл орындай алмайды — 403")
    void onlyModerator() throws Exception {
        call(get("/api/moderation/farmers/pending"), newBuyer(), null, 403);
        call(get("/api/moderation/farmers/pending"), loginDemo("aidar@farm.kz"), null, 403);
    }

    private long pendingId(String admin, String email) throws Exception {
        for (JsonNode farmer : call(get("/api/moderation/farmers/pending"), admin, null, 200)) {
            if (email.equals(farmer.get("email").asText())) {
                return farmer.get("id").asLong();
            }
        }
        throw new AssertionError("Фермер PENDING тізімінде жоқ: " + email);
    }
}
