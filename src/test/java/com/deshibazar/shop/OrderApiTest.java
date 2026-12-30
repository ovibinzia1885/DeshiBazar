package com.deshibazar.shop;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OrderApiTest extends ApiTestBase {

    private int stock(JsonNode product) {
        return guest().get("/products/" + product.get("id").asLong()).at("/variants/0/stock").asInt();
    }

    private void setUpPayments(ApiClient admin, String charge) {
        admin.put("/admin/settings", map("deliveryInsideDhaka", 70, "deliveryOutsideDhaka", 150, "onlineChargePercent", charge,
                "bkashNumber", "01711111111", "nagadNumber", ""), 200);
    }

    @Test
    void cashOrderFromCartToDelivery() {
        ApiClient customer = customer();
        ApiClient admin = admin();
        JsonNode product = firstProduct("panjabi");
        JsonNode order = order(customer, product, "CASH_ON_DELIVERY", null, 201);
        assertThat(order.get("orderNumber").asText()).matches("DB\\d{6}-[A-Z2-9]{6}");
        assertThat(order.get("deliveryFee").asInt()).isEqualTo(70);
        assertThat(order.get("district").asText()).isEqualTo("Dhaka");
        assertThat(stock(product)).isEqualTo(product.at("/variants/0/stock").asInt() - 1);
        assertThat(customer.get("/cart").get("lines")).isEmpty();
        assertThat(customer.get("/orders").get("total").asInt()).isEqualTo(1);

        String status = "/admin/orders/" + order.get("id").asLong() + "/status";
        admin.put(status, map("status", "DELIVERED"), 400);
        for (String next : new String[]{"CONFIRMED", "SHIPPED", "DELIVERED"}) {
            order = admin.put(status, map("status", next), 200);
        }
        assertThat(order.at("/paymentStatus/value").asText()).isEqualTo("PAID");
        admin.put(status, map("status", "CANCELLED"), 400);
    }

    @Test
    void outsideDhakaCostsMoreAndAChangedTotalIsRefused() {
        ApiClient customer = customer();
        customer.put("/account/addresses/" + customer.get("/account/addresses").at("/0/id").asLong(), map("label", "Home",
                "recipientName", "Rahim", "phone", "01700000002", "district", "Khulna", "area", "Sadar", "details", "House 1"), 200);
        JsonNode product = firstProduct("wallet");
        assertThat(order(customer, product, "CASH_ON_DELIVERY", null, 400).get("message").asText()).contains("total");
        double subtotal = customer.get("/cart").get("subtotal").asDouble();
        JsonNode order = customer.post("/orders", checkout(customer, "CASH_ON_DELIVERY", null, subtotal + 150), 201);
        assertThat(order.get("deliveryFee").asInt()).isEqualTo(150);
    }

    @Test
    void thanKaporHasTheChargeOfTheChosenCourier() {
        ApiClient customer = customer();
        JsonNode cloth = firstProduct("panjabi-than-kapor");
        JsonNode courier = find(guest().get("/catalog").get("couriers"), "name", "Steadfast Courier");
        JsonNode cart = customer.post("/cart", map("variantId", firstVariant(cloth), "quantity", 1, "length", cloth.at("/lengths/0").decimalValue()), 200);
        assertThat(cart.get("hasFabric").asBoolean()).isTrue();
        Map<String, Object> data = checkout(customer, "CASH_ON_DELIVERY", null, cart.get("subtotal").asDouble() + 70);
        assertThat(customer.post("/orders", data, 400).get("fields").has("courierId")).isTrue();
        data.put("courierId", courier.get("id").asLong());
        assertThat(customer.post("/orders", data, 400).get("message").asText()).contains("total");
        data.put("expectedTotal", cart.get("subtotal").asDouble() + 75);
        JsonNode order = customer.post("/orders", data, 201);
        assertThat(order.get("deliveryFee").asInt()).isEqualTo(75);
        assertThat(order.get("courier").asText()).isEqualTo("Steadfast Courier");
    }

    @Test
    void otherProductsIgnoreTheCourier() {
        ApiClient customer = customer();
        JsonNode order = order(customer, firstProduct("wallet"), "CASH_ON_DELIVERY", null, 201);
        assertThat(order.get("deliveryFee").asInt()).isEqualTo(70);
        assertThat(order.get("courier").isNull()).isTrue();
    }

    @Test
    void withoutAnActiveCourierThanKaporHasTheNormalCharge() {
        ApiClient admin = admin();
        for (JsonNode c : admin.get("/admin/couriers")) {
            admin.put("/admin/couriers/" + c.get("id").asLong(), map("name", c.get("name").asText(), "insideDhaka", 80, "outsideDhaka", 140, "active", false), 200);
        }
        JsonNode order = order(customer(), firstProduct("panjabi-than-kapor"), "CASH_ON_DELIVERY", null, 201);
        assertThat(order.get("deliveryFee").asInt()).isEqualTo(70);
    }

    @Test
    void cancellingGivesTheStockBack() {
        JsonNode product = firstProduct("belt");
        JsonNode order = order(customer(), product, "CASH_ON_DELIVERY", null, 201);
        admin().put("/admin/orders/" + order.get("id").asLong() + "/status", map("status", "CANCELLED"), 200);
        assertThat(stock(product)).isEqualTo(product.at("/variants/0/stock").asInt());
    }

    @Test
    void bkashIsCheckedByTheAdmin() {
        ApiClient admin = admin();
        ApiClient customer = customer();
        JsonNode wallet = firstProduct("wallet");
        assertThat(order(customer, wallet, "BKASH", "9F7G5H2K1L", 400).get("fields").has("paymentMethod")).isTrue();
        setUpPayments(admin, "0");
        double total = customer.get("/cart").get("subtotal").asDouble() + 70;
        assertThat(customer.post("/orders", checkout(customer, "BKASH", "no", total), 400).get("fields").has("transactionId")).isTrue();
        JsonNode order = customer.post("/orders", checkout(customer, "BKASH", "9f7g5h2k1l", total), 201);
        assertThat(order.at("/paymentStatus/value").asText()).isEqualTo("SUBMITTED");
        assertThat(order.get("transactionId").asText()).isEqualTo("9F7G5H2K1L");

        String path = "/admin/orders/" + order.get("id").asLong();
        assertThat(admin.put(path + "/status", map("status", "CONFIRMED"), 400).get("message").asText()).contains("payment");
        admin.put(path + "/payment", map("status", "REJECTED"), 200);
        String again = "/orders/" + order.get("orderNumber").asText() + "/transaction";
        customer.post(again, map("transactionId", "9F7G5H2K1L"), 400);
        customer.post(again, map("transactionId", "AAAABBBB11"), 200);
        admin.put(path + "/payment", map("status", "PAID"), 200);
        admin.put(path + "/status", map("status", "CONFIRMED"), 200);
        assertThat(admin.put(path + "/status", map("status", "CANCELLED"), 200).at("/paymentStatus/value").asText()).isEqualTo("REFUND_DUE");
        assertThat(order(customer, wallet, "BKASH", "AAAABBBB11", 400).get("fields").has("transactionId")).isTrue();
    }

    @Test
    void cardIsATestPaymentWithTheOnlineCharge() {
        setUpPayments(admin(), "1.85");
        ApiClient customer = customer();
        JsonNode wallet = firstProduct("wallet");
        double subtotal = customer.post("/cart", map("variantId", firstVariant(wallet), "quantity", 1), 200).get("subtotal").asDouble();
        double charge = Math.floor(subtotal * 1.85 / 100 + 0.5);
        JsonNode order = customer.post("/orders", checkout(customer, "BANK_CARD", null, Math.round((subtotal + 70 + charge) * 100) / 100.0), 201);
        assertThat(order.get("onlineCharge").asDouble()).isEqualTo(charge);
        String pay = "/orders/" + order.get("orderNumber").asText() + "/test-card-payment";
        admin().post(pay, map("success", true), 404);
        assertThat(customer.post(pay, map("success", true), 200).at("/paymentStatus/value").asText()).isEqualTo("PAID");
        customer.post(pay, map("success", true), 400);
    }

    @Test
    void ordersArePrivate() {
        String number = order(customer(), firstProduct("wallet"), "CASH_ON_DELIVERY", null, 201).get("orderNumber").asText();
        guest().get("/orders/" + number, 401);
        admin().get("/orders/" + number, 404);
    }

    @Test
    void reviewsAndReturnsNeedADeliveredOrder() {
        ApiClient customer = customer();
        ApiClient admin = admin();
        JsonNode wallet = firstProduct("wallet");
        String review = "/account/reviews/" + wallet.get("id").asLong();
        Map<String, Object> stars = map("rating", 4, "comment", "Good leather");
        customer.put(review, stars, 400);
        JsonNode order = order(customer, wallet, "CASH_ON_DELIVERY", null, 201);
        Map<String, Object> request = map("type", "RETURN", "orderNumber", order.get("orderNumber").asText(), "productName", wallet.get("name").asText(),
                "reason", "Damaged or torn", "description", "The zip is broken", "phone", "01700000002");
        customer.post("/account/support", request, 400);
        for (String next : new String[]{"CONFIRMED", "SHIPPED", "DELIVERED"}) {
            admin.put("/admin/orders/" + order.get("id").asLong() + "/status", map("status", next), 200);
        }

        customer.put(review, map("rating", 6, "comment", "x"), 400);
        customer.put(review, stars, 200);
        stars.put("rating", 5);
        customer.put(review, stars, 200);
        JsonNode reviews = guest().get("/products/" + wallet.get("id").asLong() + "/reviews");
        assertThat(reviews.get("total").asInt()).isEqualTo(1);
        assertThat(reviews.get("rating").asDouble()).isEqualTo(5);
        assertThat(guest().get("/products/" + wallet.get("id").asLong()).get("reviews").asInt()).isEqualTo(1);

        assertThat(admin.post("/account/support", request, 400).get("fields").has("orderNumber")).isTrue();
        customer.post("/account/support", request, 200);
        customer.post("/account/support", request, 400);
        long id = admin.get("/admin/support").at("/items/0/id").asLong();
        admin.put("/admin/support/" + id, map("status", "APPROVED", "answer", "We collect it tomorrow"), 200);
        assertThat(customer.get("/account/support").at("/0/answer").asText()).isEqualTo("We collect it tomorrow");
        admin.delete("/admin/reviews/" + admin.get("/admin/reviews").at("/items/0/id").asLong(), 200);
        assertThat(guest().get("/products/" + wallet.get("id").asLong() + "/reviews").get("total").asInt()).isZero();
    }
}
