package kz.agromarket.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** US-03, US-04: өнімдер CRUD (Builder) және каталог сүзгісі (Specification) — нақты PostgreSQL */
@DisplayName("Integration · US-03, US-04 Өнімдер және каталог")
class CatalogIntegrationTest extends IntegrationTestBase {

    private static Map<String, Object> product(String name, int price) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("categoryId", 1);
        body.put("pricePerKg", price);
        body.put("stockKg", 200);
        body.put("organic", false);
        return body;
    }

    @Test
    @DisplayName("US-04: сүзгілер бірге қолданылады, пагинация 1-беттен")
    void filterAndPagination() throws Exception {
        JsonNode page = call(get("/api/products").param("category", "Көкөніс").param("organic", "true"),
                null, null, 200);

        assertEquals(1, page.get("page").asInt());
        assertEquals(20, page.get("size").asInt());
        assertTrue(page.get("items").size() > 0);
        for (JsonNode item : page.get("items")) {
            assertEquals("Көкөніс", item.get("category").asText());
            assertTrue(item.get("organic").asBoolean());
        }
    }

    @Test
    @DisplayName("US-04: расталмаған фермердің өнімі каталогта көрінбейді, нәтиже жоқ — бос тізім")
    void onlyVerifiedFarmers() throws Exception {
        JsonNode page = call(get("/api/products").param("region", "Шымкент"), null, null, 200);

        assertEquals(0, page.get("total").asInt()); // Шымкенттегі Асқар әлі расталмаған
    }

    @Test
    @DisplayName("US-03: фермер CRUD — 201 → 200 → 200 → 204 → 404")
    void farmerCrud() throws Exception {
        String farmer = loginDemo("aidar@farm.kz");

        JsonNode created = call(post("/api/products"), farmer, product("Тест қиярі", 350), 201);
        long id = created.get("id").asLong();
        assertEquals("Айдар фермасы", created.get("farmName").asText());

        call(get("/api/products/" + id), null, null, 200);
        JsonNode updated = call(put("/api/products/" + id), farmer, product("Тест қиярі", 400), 200);
        assertEquals(400, updated.get("pricePerKg").asInt());

        call(delete("/api/products/" + id), farmer, null, 204);
        call(get("/api/products/" + id), null, null, 404);
    }

    @Test
    @DisplayName("US-03: сатып алушы өнім қоса алмайды — 403")
    void buyerCannotCreateProduct() throws Exception {
        call(post("/api/products"), newBuyer(), product("Тыйым", 100), 403);
    }

    @Test
    @DisplayName("US-03: фермер басқа фермердің өнімін өзгерте алмайды — 403")
    void cannotEditForeignProduct() throws Exception {
        long tomato = productId("Қызанақ"); // Айдардікі
        call(put("/api/products/" + tomato), loginDemo("gulnar@farm.kz"), product("Қызанақ", 1), 403);
    }

    @Test
    @DisplayName("US-03: баға 0 — 400, fieldErrors-та pricePerKg")
    void validation() throws Exception {
        JsonNode error = call(post("/api/products"), loginDemo("aidar@farm.kz"), product("Қате", 0), 400);

        assertTrue(error.get("fieldErrors").has("pricePerKg"));
    }
}
