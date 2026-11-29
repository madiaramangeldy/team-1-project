package kz.agromarket.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Integration тесттердің ортақ негізі.
 *
 * Unit-тесттен айырмашылығы: мұнда бәрі нақты — Spring контексті, Security, Flyway миграциялары
 * және Docker-де көтерілген PostgreSQL 16 (Testcontainers). Сұраныс контроллерден дерекқорға дейін өтеді.
 *
 * Контейнер барлық тест кластарына БІР рет іске қосылады (static блок) — тесттер жылдам жүреді.
 * Іске қосу үшін Docker жұмыс істеп тұруы керек (Docker Desktop немесе GitHub Actions).
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTestBase {

    protected static final String DEMO_PASSWORD = "secret123";

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("agromarket")
            .withUsername("agromarket")
            .withPassword("agromarket");

    static {
        POSTGRES.start();
    }

    /** application.yml-дағы мекенжайларды тесттік мәндермен ауыстырамыз */
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        // Сыртқы ауа райы API-ы тесттерде шақырылмайды: әдейі жауап бермейтін мекенжай (қатені өңдеуді тексеру үшін)
        registry.add("agromarket.weather.base-url", () -> "http://localhost:1");
        registry.add("agromarket.weather.timeout-ms", () -> "500");
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    /** Сұраныс жіберіп, күтілген статусты тексереді және JSON жауабын қайтарады */
    protected JsonNode call(MockHttpServletRequestBuilder request, String token, Object body, int expectedStatus)
            throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        String content = mvc.perform(request)
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return content.isEmpty() ? null : json.readTree(content);
    }

    protected String login(String email, String password) throws Exception {
        JsonNode response = call(post("/api/auth/login"), null, Map.of("email", email, "password", password), 200);
        return response.get("token").asText();
    }

    protected String loginDemo(String email) throws Exception {
        return login(email, DEMO_PASSWORD);
    }

    /** Әр тестке жаңа сатып алушы — тесттер бір-бірінің себетіне әсер етпейді */
    protected String newBuyer() throws Exception {
        String email = "buyer-" + UUID.randomUUID() + "@test.kz";
        call(post("/api/auth/register"), null,
                Map.of("email", email, "password", DEMO_PASSWORD, "name", "Тест кафесі", "role", "BUYER"), 201);
        return login(email, DEMO_PASSWORD);
    }

    /** Каталогтан өнім id-ін атауы бойынша табу (seed-деректер) */
    protected long productId(String name) throws Exception {
        JsonNode page = call(get("/api/products").param("q", name), null, null, 200);
        return page.get("items").get(0).get("id").asLong();
    }
}
