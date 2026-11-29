package kz.agromarket.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * E2E сценарийлер: қосымша нақты HTTP портта іске қосылады, сұраныстар желі арқылы жүреді —
 * фронтенд жасайтын әрекеттер ретімен, бірнеше рөл кезекпен (сатып алушы → фермер → курьер).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("E2E · Толық сценарийлер")
class EndToEndScenarioTest extends IntegrationTestBase {

    @Autowired
    private TestRestTemplate rest;

    @Test
    @DisplayName("Сценарий 1: тіркелу → себет → өзі алып кету → төлем → фермер берді → пікір → рейтинг")
    void buyerPickupAndReview() {
        String buyer = registerBuyer();
        long apple = findProduct("Алма");
        send(HttpMethod.POST, "/api/cart/items", buyer, Map.of("productId", apple, "quantityKg", 6));

        JsonNode order = send(HttpMethod.POST, "/api/orders", buyer, checkout("Алматы облысы", "PICKUP", "CARD"));
        long orderId = order.get("id").asLong();
        assertEquals("PAID", send(HttpMethod.POST, "/api/orders/" + orderId + "/pay", buyer, null)
                .get("status").asText());

        // Фермер өз кабинетінде тапсырысты көріп, сатып алушыға береді (State: NEW → DELIVERED)
        String farmer = login("aidar@farm.kz");
        long subOrderId = -1;
        for (JsonNode o : send(HttpMethod.GET, "/api/farmer/orders", farmer, null)) {
            if (o.get("orderId").asLong() == orderId) {
                subOrderId = o.get("subOrderId").asLong();
            }
        }
        assertTrue(subOrderId > 0, "Фермер тапсырысты көруі керек");
        send(HttpMethod.POST, "/api/farmer/orders/" + subOrderId + "/hand-over", farmer, null);

        JsonNode mine = send(HttpMethod.GET, "/api/orders", buyer, null).get(0);
        assertEquals("DELIVERED", mine.get("subOrders").get(0).get("deliveryStatus").asText());

        // Пікір → фермер рейтингі жаңарады
        send(HttpMethod.POST, "/api/reviews", buyer, Map.of("subOrderId", subOrderId, "rating", 5, "comment", "Тәтті!"));
        long farmerId = mine.get("subOrders").get(0).get("farmerId").asLong();
        JsonNode profile = send(HttpMethod.GET, "/api/farmers/" + farmerId, null, null);
        assertTrue(profile.get("rating").isNumber(), "Рейтинг есептелуі керек");
        assertTrue(profile.get("reviewsCount").asInt() >= 1);
    }

    @Test
    @DisplayName("Сценарий 2: қолма-қол → курьер алды → фермерден алды → жеткізді → ақшаны алды → PAID")
    void courierCashDelivery() {
        String buyer = registerBuyer();
        send(HttpMethod.POST, "/api/cart/items", buyer, Map.of("productId", findProduct("Картоп"), "quantityKg", 15));
        long orderId = send(HttpMethod.POST, "/api/orders", buyer, checkout("Астана", "CITY_COURIER", "CASH"))
                .get("id").asLong();
        assertEquals("AWAITING_CASH", send(HttpMethod.POST, "/api/orders/" + orderId + "/pay", buyer, null)
                .get("status").asText());

        String courier = login("courier@agromarket.kz");
        long subOrderId = -1;
        for (JsonNode d : send(HttpMethod.GET, "/api/courier/deliveries/available", courier, null)) {
            if (d.get("orderId").asLong() == orderId) {
                subOrderId = d.get("subOrderId").asLong();
            }
        }
        assertTrue(subOrderId > 0, "Тапсырыс курьерге қолжетімді болуы керек");

        send(HttpMethod.POST, "/api/courier/deliveries/" + subOrderId + "/take", courier, null);
        send(HttpMethod.POST, "/api/courier/deliveries/" + subOrderId + "/pick-up", courier, null);
        send(HttpMethod.POST, "/api/courier/deliveries/" + subOrderId + "/deliver", courier, null);
        assertEquals("PAID", send(HttpMethod.POST, "/api/courier/orders/" + orderId + "/confirm-cash", courier, null)
                .get("status").asText());

        JsonNode mine = send(HttpMethod.GET, "/api/orders", buyer, null).get(0);
        assertEquals("PAID", mine.get("status").asText());
        assertEquals("DELIVERED", mine.get("subOrders").get(0).get("deliveryStatus").asText());
        assertEquals("Курьер Ерлан", mine.get("subOrders").get(0).get("courierName").asText());
    }

    // ---------- HTTP көмекшілері ----------

    private JsonNode send(HttpMethod method, String path, String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        ResponseEntity<JsonNode> response = rest.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
        assertTrue(response.getStatusCode().is2xxSuccessful(),
                method + " " + path + " → " + response.getStatusCode() + " " + response.getBody());
        return response.getBody();
    }

    private String login(String email) {
        return send(HttpMethod.POST, "/api/auth/login", null, Map.of("email", email, "password", DEMO_PASSWORD))
                .get("token").asText();
    }

    private String registerBuyer() {
        String email = "e2e-" + UUID.randomUUID() + "@test.kz";
        ResponseEntity<JsonNode> created = rest.postForEntity("/api/auth/register",
                Map.of("email", email, "password", DEMO_PASSWORD, "name", "E2E дүкені", "role", "BUYER"), JsonNode.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        return login(email);
    }

    private long findProduct(String name) {
        return send(HttpMethod.GET, "/api/products?q=" + name, null, null).get("items").get(0).get("id").asLong();
    }

    private static Map<String, Object> checkout(String region, String delivery, String payment) {
        Map<String, Object> body = new HashMap<>();
        body.put("deliveryRegion", region);
        body.put("deliveryMethod", delivery);
        body.put("distanceKm", 0);
        body.put("paymentMethod", payment);
        return body;
    }
}
