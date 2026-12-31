package com.deshibazar.shop;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class AdminApiTest extends ApiTestBase {

    private JsonNode category(String slug) {
        return find(guest().get("/catalog").get("categories"), "slug", slug);
    }

    private Map<String, Object> panjabi(Object... variants) {
        JsonNode category = category("panjabi");
        return map("name", "Test Panjabi", "description", "Soft cotton", "categoryId", category.get("id").asLong(),
                "subcategoryId", category.at("/subcategories/0/id").asLong(), "price", 1500, "featured", true, "variants", List.of(variants));
    }

    private static Map<String, Object> variant(String colour, String size, Object stock) {
        return map("colour", colour, "size", size, "stock", stock);
    }

    private static byte[] photo(int width, int height) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpg", out);
        return out.toByteArray();
    }

    @Test
    void onlyTheAdminComesIn() {
        for (String path : new String[]{"/admin/dashboard", "/admin/orders", "/admin/settings", "/admin/customers"}) {
            guest().get(path, 401);
            customer().get(path, 403);
            admin().get(path, 200);
        }
        customer().delete("/admin/products/1", 403);
    }

    @Test
    void aNewPhotoGetsTheFrameAndCanBeTheMainPicture() throws IOException {
        ApiClient admin = admin();
        long id = admin.saveProduct(null, panjabi(variant("White", "M (40)", 3)), 201, photo(400, 500)).get("id").asLong();
        String first = guest().get("/products/" + id).at("/images/0").asText();
        assertThat(first).startsWith("/uploads/");
        BufferedImage stored = ImageIO.read(new File("target/test-uploads", first.substring("/uploads/".length())));
        assertThat(stored.getWidth()).isEqualTo(1000);
        assertThat(stored.getHeight()).isEqualTo(1250);

        Map<String, Object> change = panjabi(variant("White", "M (40)", 3));
        change.put("images", List.of("new:0", first, "/uploads/of-somebody-else.jpg"));
        admin.saveProduct(id, change, 200, photo(900, 600));
        JsonNode images = guest().get("/products/" + id).get("images");
        assertThat(images).hasSize(2);
        assertThat(images.get(1).asText()).isEqualTo(first);
        assertThat(guest().get("/home").at("/slides/0/id").asLong()).isEqualTo(id);
        assertThat(admin.saveProduct(id, change, 400, "no picture".getBytes()).get("fields").has("images")).isTrue();
    }

    @Test
    void picturesAroundAProductMakeA360View() throws IOException {
        ApiClient admin = admin();
        Map<String, Object> product = panjabi(variant("White", "M (40)", 3));
        byte[][] photos = new byte[9][];
        Arrays.fill(photos, photo(400, 500));
        product.put("images", List.of("new:0"));
        product.put("spinImages", IntStream.rangeClosed(1, 8).mapToObj(i -> "new:" + i).toList());
        long id = admin.saveProduct(null, product, 201, photos).get("id").asLong();
        JsonNode saved = guest().get("/products/" + id);
        assertThat(saved.get("images")).hasSize(1);
        assertThat(saved.get("spinImages")).hasSize(8);

        // The turn stays when only something else is changed, and seven pictures are not enough.
        List<String> spin = new ArrayList<>();
        saved.get("spinImages").forEach(url -> spin.add(url.asText()));
        product.put("images", List.of(saved.at("/images/0").asText()));
        product.put("spinImages", spin);
        admin.saveProduct(id, product, 200);
        assertThat(guest().get("/products/" + id).get("spinImages")).isEqualTo(saved.get("spinImages"));
        product.put("spinImages", spin.subList(0, 7));
        assertThat(admin.saveProduct(id, product, 400).get("fields").has("spinImages")).isTrue();
        product.put("spinImages", List.of());
        admin.saveProduct(id, product, 200);
        assertThat(guest().get("/products/" + id).get("spinImages")).isEmpty();
    }

    @Test
    void coloursAndSizesCanBeAddedChangedAndRemoved() {
        ApiClient admin = admin();
        long id = admin.saveProduct(null, panjabi(variant("White", "M (40)", 3), variant("White", "L (42)", 0)), 201).get("id").asLong();
        JsonNode before = guest().get("/products/" + id).get("variants");
        ApiClient browser = guest();
        browser.post("/cart", map("variantId", before.at("/0/id").asLong(), "quantity", 1), 200);
        browser.post("/cart", map("variantId", before.at("/1/id").asLong(), "quantity", 1), 400);

        admin.saveProduct(id, panjabi(variant("White", "L (42)", 7), variant("Navy", "M (40)", 2)), 200);
        JsonNode after = guest().get("/products/" + id).get("variants");
        assertThat(after).hasSize(2);
        assertThat(find(after, "size", "L (42)").get("id")).isEqualTo(find(before, "size", "L (42)").get("id"));
        assertThat(find(after, "size", "L (42)").get("stock").asInt()).isEqualTo(7);
        assertThat(browser.get("/cart").get("lines")).isEmpty();
    }

    @Test
    void wrongProductsAreRefused() {
        ApiClient admin = admin();
        Map<String, Object> product = panjabi(variant("White", "", 3));
        assertThat(admin.saveProduct(null, product, 400).get("fields").has("variants")).isTrue();
        product = panjabi(variant("White", "M (40)", 3), variant(" White", "M (40) ", 1));
        assertThat(admin.saveProduct(null, product, 400).get("fields").has("variants")).isTrue();
        assertThat(admin.saveProduct(null, panjabi(variant("White", "M (40)", 1.5)), 400).get("fields").has("variants")).isTrue();
        assertThat(admin.saveProduct(null, panjabi(variant("White", "M (40)", null)), 400).get("fields").has("variants")).isTrue();
        product = panjabi(variant("White", "M (40)", 3));
        product.put("discountPrice", 1500);
        assertThat(admin.saveProduct(null, product, 400).get("fields").has("discountPrice")).isTrue();
        product = panjabi(variant("White", "M (40)", 3));
        product.put("subcategoryId", category("belt").at("/subcategories/0/id").asLong());
        assertThat(admin.saveProduct(null, product, 400).get("fields").has("subcategoryId")).isTrue();
    }

    @Test
    void deletingAProductKeepsOldOrders() {
        ApiClient customer = customer();
        JsonNode wallet = firstProduct("wallet");
        String number = order(customer, wallet, "CASH_ON_DELIVERY", null, 201).get("orderNumber").asText();
        customer.post("/cart", map("variantId", firstVariant(wallet), "quantity", 1), 200);
        ApiClient admin = admin();
        admin.delete("/admin/products/" + wallet.get("id").asLong(), 200);
        guest().get("/products/" + wallet.get("id").asLong(), 404);
        assertThat(customer.get("/cart").get("lines")).isEmpty();
        JsonNode order = customer.get("/orders/" + number);
        assertThat(order.at("/items/0/name").asText()).isEqualTo(wallet.get("name").asText());
        admin.put("/admin/orders/" + order.get("id").asLong() + "/status", map("status", "CANCELLED"), 200);
    }

    @Test
    void newTypesAppearInTheCatalog() {
        ApiClient admin = admin();
        long category = category("panjabi").get("id").asLong();
        long id = admin.post("/admin/types", map("categoryId", category, "name", "Boishakh"), 200).get("id").asLong();
        assertThat(admin.post("/admin/types", map("categoryId", category, "name", "boishakh "), 400).get("fields").has("name")).isTrue();
        admin.put("/admin/types/" + id, map("categoryId", category, "name", "Pohela Boishakh"), 200);
        find(category("panjabi").get("subcategories"), "name", "Pohela Boishakh");
        admin.delete("/admin/types/" + id, 200);
        admin.delete("/admin/types/" + find(category("panjabi").get("subcategories"), "name", "Holud").get("id").asLong(), 400);
    }

    @Test
    void deliveryFeesCanBeChanged() {
        ApiClient admin = admin();
        Map<String, Object> settings = map("deliveryInsideDhaka", 80, "deliveryOutsideDhaka", 160, "onlineChargePercent", 1.5,
                "bkashNumber", "+8801711111111", "nagadNumber", " ");
        admin.put("/admin/settings", settings, 400);
        settings.put("nagadNumber", "");
        admin.put("/admin/settings", settings, 200);
        JsonNode catalog = guest().get("/catalog");
        assertThat(catalog.get("deliveryInsideDhaka").asInt()).isEqualTo(80);
        assertThat(find(catalog.get("payments"), "method", "BKASH").get("number").asText()).isEqualTo("01711111111");
        assertThat(find(catalog.get("payments"), "method", "NAGAD").get("available").asBoolean()).isFalse();
        settings.put("deliveryInsideDhaka", -1);
        assertThat(admin.put("/admin/settings", settings, 400).get("fields").has("deliveryInsideDhaka")).isTrue();
    }

    @Test
    void couriersAreManagedByTheAdminOnly() {
        ApiClient admin = admin();
        Map<String, Object> redx = map("name", " RedX ", "insideDhaka", 60, "outsideDhaka", 120, "active", true);
        customer().post("/admin/couriers", redx, 403);
        admin.post("/admin/couriers", redx, 200);
        assertThat(admin.post("/admin/couriers", map("name", "redx", "insideDhaka", 1, "outsideDhaka", 1, "active", true), 400).get("fields").has("name")).isTrue();
        assertThat(admin.post("/admin/couriers", map("name", "X", "insideDhaka", -1, "outsideDhaka", null, "active", true), 400).get("fields")).hasSize(2);
        String path = "/admin/couriers/" + find(guest().get("/catalog").get("couriers"), "name", "RedX").get("id").asLong();
        redx.put("active", false);
        admin.put(path, redx, 200);
        assertThat(guest().get("/catalog").get("couriers")).noneMatch(c -> c.get("name").asText().equals("RedX"));
        admin.delete(path, 200);
        admin.delete(path, 404);
    }

    @Test
    void theDashboardCountsWhatWaits() {
        order(customer(), firstProduct("wallet"), "CASH_ON_DELIVERY", null, 201);
        JsonNode dashboard = admin().get("/admin/dashboard");
        assertThat(dashboard.get("pendingOrders").asInt()).isEqualTo(1);
        assertThat(dashboard.get("latestOrders")).hasSize(1);
    }
}
