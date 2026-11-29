package kz.agromarket.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * US-05 – US-12: себет, тапсырыс, төлем — паттерндер нақты дерекқормен бірге:
 * Decorator (баға), Strategy + Factory (жеткізу), Chain (тексерулер), Adapter (төлем), Observer (оқиғалар).
 */
@DisplayName("Integration · US-05 – US-12 Себет, тапсырыс, төлем")
class OrderIntegrationTest extends IntegrationTestBase {

    private static Map<String, Object> checkout(String region, String delivery, String payment, String promo) {
        Map<String, Object> body = new HashMap<>();
        body.put("deliveryRegion", region);
        body.put("deliveryMethod", delivery);
        body.put("distanceKm", 0);
        body.put("paymentMethod", payment);
        body.put("promoCode", promo);
        return body;
    }

    private void addToCart(String buyer, long productId, int kg) throws Exception {
        call(post("/api/cart/items"), buyer, Map.of("productId", productId, "quantityKg", kg), 200);
    }

    @Test
    @DisplayName("Preview: 60 кг қызанақ — көтерме 10% → маусымдық 5% → AGRO10 10%, курьер 1500 ₸")
    void previewAppliesAllPatterns() throws Exception {
        String buyer = newBuyer();
        addToCart(buyer, productId("Қызанақ"), 60);

        JsonNode preview = call(post("/api/orders/preview"), buyer,
                checkout("Алматы", "CITY_COURIER", "CARD", "AGRO10"), 200);

        // 36 000 → 32 400 → 30 780 → 27 702
        assertEquals(0, new BigDecimal("27702").compareTo(preview.get("itemsTotal").decimalValue()));
        assertEquals(0, new BigDecimal("1500").compareTo(preview.get("deliveryCost").decimalValue()));
        assertEquals(0, new BigDecimal("29202").compareTo(preview.get("total").decimalValue()));
        assertEquals(3, preview.get("lines").get(0).get("discounts").size());
    }

    @Test
    @DisplayName("Chain: жеткізу жоқ өңір — 400 REGION_NOT_SUPPORTED, тапсырыс жасалмайды")
    void unsupportedRegion() throws Exception {
        String buyer = newBuyer();
        addToCart(buyer, productId("Қызанақ"), 10);

        JsonNode error = call(post("/api/orders"), buyer, checkout("Шымкент", "CITY_COURIER", "CARD", null), 400);

        assertEquals("REGION_NOT_SUPPORTED", error.get("code").asText());
        assertEquals(0, call(get("/api/orders"), buyer, null, 200).size());
    }

    @Test
    @DisplayName("Карта → PAID; Observer: қалдық азаяды, фермерге хабарлама, статистика жаңарады")
    void cardPaymentTriggersObservers() throws Exception {
        long tomato = productId("Қызанақ");
        String farmer = loginDemo("aidar@farm.kz");
        BigDecimal stockBefore = call(get("/api/products/" + tomato), null, null, 200).get("stockKg").decimalValue();
        BigDecimal revenueBefore = call(get("/api/farmer/stats"), farmer, null, 200).get("revenue").decimalValue();

        String buyer = newBuyer();
        addToCart(buyer, tomato, 10);
        JsonNode order = call(post("/api/orders"), buyer, checkout("Алматы", "CITY_COURIER", "CARD", null), 201);
        assertEquals("CREATED", order.get("status").asText());

        JsonNode paid = call(post("/api/orders/" + order.get("id").asLong() + "/pay"), buyer, null, 200);
        assertEquals("PAID", paid.get("status").asText());
        assertEquals("stripe", paid.get("payment").get("provider").asText());

        BigDecimal stockAfter = call(get("/api/products/" + tomato), null, null, 200).get("stockKg").decimalValue();
        assertEquals(0, stockBefore.subtract(BigDecimal.TEN).compareTo(stockAfter));

        BigDecimal revenueAfter = call(get("/api/farmer/stats"), farmer, null, 200).get("revenue").decimalValue();
        BigDecimal subTotal = paid.get("subOrders").get(0).get("total").decimalValue();
        assertEquals(0, revenueBefore.add(subTotal).compareTo(revenueAfter));

        String expected = "№" + order.get("id").asLong() + ":";
        boolean notified = false;
        for (JsonNode n : call(get("/api/notifications"), farmer, null, 200)) {
            notified |= n.get("text").asText().contains(expected);
        }
        assertTrue(notified, "Фермерге хабарлама келуі керек");
    }

    @Test
    @DisplayName("Қолма-қол → AWAITING_CASH; төленген тапсырысты қайта төлеуге болмайды — 409")
    void cashAndDoublePayment() throws Exception {
        String buyer = newBuyer();
        addToCart(buyer, productId("Картоп"), 20);
        long orderId = call(post("/api/orders"), buyer, checkout("Астана", "CITY_COURIER", "CASH", null), 201)
                .get("id").asLong();

        assertEquals("AWAITING_CASH", call(post("/api/orders/" + orderId + "/pay"), buyer, null, 200)
                .get("status").asText());
        call(post("/api/orders/" + orderId + "/pay"), buyer, null, 409);
    }
}
