package com.deshibazar.shop;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ShopApiTest extends ApiTestBase {

    @Test
    void theCatalogHasTypesDeliveryFeesAndOnlyPaymentsThatAreSetUp() {
        JsonNode catalog = guest().get("/catalog");
        assertThat(catalog.get("categories")).hasSize(5);
        assertThat(catalog.get("categories")).allSatisfy(c -> assertThat(c.get("subcategories")).isNotEmpty());
        assertThat(catalog.get("districts")).hasSize(64);
        assertThat(catalog.get("deliveryInsideDhaka").asInt()).isEqualTo(70);
        assertThat(catalog.get("deliveryOutsideDhaka").asInt()).isEqualTo(150);
        assertThat(find(catalog.get("payments"), "method", "CASH_ON_DELIVERY").get("available").asBoolean()).isTrue();
        assertThat(find(catalog.get("payments"), "method", "BKASH").get("available").asBoolean()).isFalse();
    }

    @Test
    void theSliderMixesPanjabiWalletsAndBags() {
        assertThat(guest().get("/home").get("slides")).extracting(s -> s.get("categoryName").asText())
                .containsExactly("Panjabi", "Wallet", "Bag", "Panjabi", "Wallet", "Bag", "Panjabi");
    }

    @Test
    void searchFindsPartsOfWordsInAnyOrder() {
        for (String text : new String[]{"pan blu", "BLUE   panj", "embroid roy"}) {
            assertThat(guest().get("/products?category=panjabi&q=" + text).get("items")).as(text)
                    .extracting(p -> p.get("name").asText()).contains("Royal Blue Embroidered Panjabi");
        }
        assertThat(guest().get("/products?q=maroon").get("items")).extracting(p -> p.get("name").asText())
                .contains("Maroon Silk Blend Panjabi", "Passport Travel Wallet");
        assertThat(guest().get("/products?q=walle zzz").get("total").asInt()).isZero();
        assertThat(guest().get("/products?q=' or 1=1 --").get("total").asInt()).isZero();
    }

    @Test
    void clothIsOfferedForShirtsToo() {
        JsonNode cloth = firstProduct("panjabi-than-kapor");
        assertThat(cloth.get("lengths")).extracting(JsonNode::asDouble).containsExactly(2.0, 2.25, 2.5, 3.0, 3.5, 4.0);
        assertThat(guest().get("/products?q=formal shirt").get("total").asInt()).isEqualTo(2);
    }

    @Test
    void productsAreFilteredSortedAndPaged() {
        ApiClient guest = guest();
        JsonNode all = guest.get("/products");
        assertThat(all.get("items")).hasSize(8);
        assertThat(all.get("pages").asInt()).isEqualTo((all.get("total").asInt() + 7) / 8);
        JsonNode secondPage = guest.get("/products?category=panjabi&page=1");
        assertThat(secondPage.get("pages").asInt()).isEqualTo(2);
        assertThat(secondPage.get("items").size()).isEqualTo(secondPage.get("total").asInt() - 8);
        assertThat(guest.get("/products?size=50").get("items")).hasSize(8);

        JsonNode panjabi = find(guest.get("/catalog").get("categories"), "slug", "panjabi");
        JsonNode holud = find(panjabi.get("subcategories"), "name", "Holud");
        JsonNode found = guest.get("/products?category=panjabi&type=" + holud.get("id").asLong());
        assertThat(found.get("total").asInt()).isEqualTo(holud.get("products").asInt()).isPositive();
        assertThat(found.at("/items/0/subcategoryName").asText()).isEqualTo("Holud");

        JsonNode cheap = guest.get("/products?sort=price_asc&max=1000").get("items");
        for (int i = 1; i < cheap.size(); i++) {
            assertThat(cheap.get(i).get("effectivePrice").asDouble()).isBetween(cheap.get(i - 1).get("effectivePrice").asDouble(), 1000.0);
        }
        assertThat(guest.get("/products?q=holud").get("total").asInt()).isPositive();
        assertThat(guest.get("/products?q=%25").get("total").asInt()).isLessThan(all.get("total").asInt());
        guest.get("/products?type=abc", 400);
        guest.get("/products/999999", 404);
    }

    @Test
    void pagesFarPastTheEndAreEmptyAndNegativePagesAreTheFirst() {
        String last = "page=" + Integer.MAX_VALUE;
        ApiClient guest = guest();
        assertThat(guest.get("/products?" + last).get("items")).isEmpty();
        assertThat(guest.get("/products?page=-5").get("items")).hasSize(8);
        assertThat(guest.get("/products/" + firstProduct("panjabi").get("id").asLong() + "/reviews?" + last).at("/page/items")).isEmpty();
        assertThat(customer().get("/orders?" + last).get("items")).isEmpty();
        ApiClient admin = admin();
        for (String list : new String[]{"/admin/orders", "/admin/customers", "/admin/reviews", "/admin/support"}) {
            assertThat(admin.get(list + "?" + last).get("items")).as(list).isEmpty();
        }
    }

    @Test
    void panjabiSizesHaveNumbersAndEveryVariantItsOwnStock() {
        JsonNode product = firstProduct("panjabi");
        assertThat(product.get("variants")).allSatisfy(v -> assertThat(v.get("size").asText()).matches("(S|M|L|XL|XXL) \\(\\d\\d\\)"));
        assertThat(product.get("variants")).allSatisfy(v -> assertThat(v.get("stock").isNumber()).isTrue());
    }

    @Test
    void aGuestCartFollowsTheStockAndMovesToTheAccount() {
        JsonNode product = firstProduct("panjabi");
        int stock = product.at("/variants/0/stock").asInt();
        ApiClient browser = guest();
        browser.post("/cart", map("variantId", firstVariant(product), "quantity", stock + 1), 400);
        browser.post("/cart", map("variantId", firstVariant(product), "quantity", 0), 400);
        JsonNode cart = browser.post("/cart", map("variantId", firstVariant(product), "quantity", 1), 200);
        assertThat(cart.at("/lines/0/options").asText()).contains("Size: S (38)");
        cart = browser.put("/cart/" + cart.at("/lines/0/id").asLong(), map("quantity", 2), 200);
        assertThat(cart.get("subtotal").asDouble()).isEqualTo(2 * product.get("effectivePrice").asDouble());

        browser.signIn(ApiClient.CUSTOMER, ApiClient.CUSTOMER_PASSWORD);
        assertThat(browser.get("/session").get("cartCount").asInt()).isEqualTo(2);
        long line = browser.get("/cart").at("/lines/0/id").asLong();
        assertThat(guest().get("/cart").get("lines")).isEmpty();
        guest().delete("/cart/" + line, 400);
        assertThat(browser.delete("/cart/" + line, 200).get("lines")).isEmpty();
    }

    @Test
    void clothNeedsAnOfferedLengthAndCostsPricePerGaj() {
        JsonNode cloth = firstProduct("panjabi-than-kapor");
        ApiClient browser = guest();
        browser.post("/cart", map("variantId", firstVariant(cloth), "quantity", 1), 400);
        browser.post("/cart", map("variantId", firstVariant(cloth), "quantity", 1, "length", 2.75), 400);
        double length = cloth.at("/lengths/0").asDouble();
        JsonNode cart = browser.post("/cart", map("variantId", firstVariant(cloth), "quantity", 1, "length", length), 200);
        assertThat(cart.get("subtotal").asDouble()).isEqualTo(length * cloth.get("effectivePrice").asDouble());
    }

    @Test
    void theAdvisorAnswersWithoutAi() {
        JsonNode advice = guest().post("/advisor", Map.of("query", "best holud panjabi"), 200);
        assertThat(advice.get("ai").asBoolean()).isFalse();
        assertThat(advice.at("/best/subcategoryName").asText()).isEqualTo("Holud");
        assertThat(advice.get("others")).isNotEmpty();
        assertThat(guest().post("/advisor", Map.of("query", "qqqqqq"), 200).get("best").isNull()).isTrue();
        guest().post("/advisor", Map.of("query", " "), 400);
    }

    @Test
    void pagesOfTheFrontendAndUnknownFiles() throws Exception {
        for (String path : new String[]{"/products", "/product/5", "/admin/orders"}) {
            mvc.perform(get(path)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("<div id=\"root\">")))
                    .andExpect(header().string("Content-Security-Policy", org.hamcrest.Matchers.containsString("frame-ancestors 'none'")));
        }
        mvc.perform(get("/")).andExpect(forwardedUrl("index.html"));
        mvc.perform(get("/missing.png")).andExpect(status().isNotFound());
        mvc.perform(get("/api/unknown")).andExpect(status().isNotFound());
        mvc.perform(get("/uploads/unknown.jpg")).andExpect(status().isNotFound());
    }
}
