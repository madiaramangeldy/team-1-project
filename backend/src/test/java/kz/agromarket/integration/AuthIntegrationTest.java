package kz.agromarket.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** US-01: тіркелу, кіру, рөлдер — нақты дерекқор және Spring Security арқылы */
@DisplayName("Integration · US-01 Тіркелу және кіру")
class AuthIntegrationTest extends IntegrationTestBase {

    @Test
    @DisplayName("Тіркелу → кіру → /me: пайдаланушы дерекқорда, токенде рөлі бар")
    void registerLoginMe() throws Exception {
        String token = newBuyer();

        JsonNode me = call(get("/api/auth/me"), token, null, 200);
        assertEquals("BUYER", me.get("role").asText());
        assertTrue(me.get("email").asText().endsWith("@test.kz"));
    }

    @Test
    @DisplayName("Бірдей email — 409, қате бірыңғай JSON форматында")
    void duplicateEmail() throws Exception {
        JsonNode error = call(post("/api/auth/register"), null, Map.of("email", "cafe@mail.kz",
                "password", DEMO_PASSWORD, "name", "Қайталау", "role", "BUYER"), 409);

        assertEquals("EMAIL_TAKEN", error.get("code").asText());
        assertEquals(409, error.get("status").asInt());
        assertEquals("/api/auth/register", error.get("path").asText());
    }

    @Test
    @DisplayName("Валидация: қысқа құпиясөз — 400, қай өріс қате екені көрсетіледі")
    void validation() throws Exception {
        JsonNode error = call(post("/api/auth/register"), null,
                Map.of("email", "short@test.kz", "password", "123", "name", "Тест", "role", "BUYER"), 400);

        assertTrue(error.get("fieldErrors").has("password"));
    }

    @Test
    @DisplayName("Токенсіз қорғалған эндпоинт — 401; қате құпиясөз — 401")
    void unauthorized() throws Exception {
        call(get("/api/cart"), null, null, 401);
        call(post("/api/auth/login"), null, Map.of("email", "cafe@mail.kz", "password", "wrong-pass"), 401);
    }

    @Test
    @DisplayName("Модератор болып өзі тіркеле алмайды — 403")
    void cannotRegisterAsModerator() throws Exception {
        call(post("/api/auth/register"), null, Map.of("email", "hacker@test.kz",
                "password", DEMO_PASSWORD, "name", "Хакер", "role", "MODERATOR"), 403);
    }
}
