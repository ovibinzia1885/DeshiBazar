package com.deshibazar.shop;

import com.deshibazar.shop.config.ShopUser;
import com.deshibazar.shop.dto.ProductFilter;
import com.deshibazar.shop.dto.ProductView;
import com.deshibazar.shop.entity.Order;
import com.deshibazar.shop.repository.CategoryRepository;
import com.deshibazar.shop.repository.OrderRepository;
import com.deshibazar.shop.repository.UserRepository;
import com.deshibazar.shop.service.CartOwner;
import com.deshibazar.shop.service.CartService;
import com.deshibazar.shop.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@IntegrationTest
class ShopIntegrationTest {

    private static final String EMAIL = "customer@deshibazar.local";

    @Autowired MockMvc mvc;
    @Autowired ProductService products;
    @Autowired CartService carts;
    @Autowired CategoryRepository categories;
    @Autowired OrderRepository orders;
    @Autowired UserRepository users;

    private ProductView product(String slug, String name) {
        Long category = categories.findBySlug(slug).orElseThrow().getId();
        return products.search(category, new ProductFilter(name, null, null, null), 0).getContent().getFirst();
    }

    private ShopUser customer() {
        return new ShopUser(users.findByEmail(EMAIL).orElseThrow());
    }

    private static MockHttpServletRequestBuilder addWallet(ProductView p, int quantity) {
        return post("/cart/add").with(csrf()).param("productId", p.id().toString())
                .param("colour", p.colours().getFirst()).param("quantity", "" + quantity);
    }

    @Test
    void everyCategoryHasAtLeastEightProducts() {
        assertThat(categories.count()).isEqualTo(4);
        categories.findAll().forEach(c -> assertThat(products.search(c.getId(), new ProductFilter(null, null, null, null), 0)
                .getTotalElements()).isGreaterThanOrEqualTo(8));
    }

    @Test
    void publicPagesOpen() throws Exception {
        for (String path : List.of("/", "/products", "/category/panjabi", "/category/panjabi-than-kapor", "/category/wallet",
                "/category/belt", "/cart", "/login", "/register", "/products?q=silk&min=500&max=2000&sort=price_asc&page=0",
                "/products?min=abc&page=-3&sort=x")) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
        mvc.perform(get("/product/" + product("panjabi-than-kapor", "Rajshahi").id())).andExpect(status().isOk())
                .andExpect(content().string(containsString("3.5 gaj"))).andExpect(content().string(containsString("Silk")));
        mvc.perform(get("/category/shoes")).andExpect(status().isNotFound());
        mvc.perform(get("/product/999999")).andExpect(status().isNotFound());
    }

    @Test
    void searchFiltersAndSortsByThePriceTheCustomerPays() {
        List<BigDecimal> prices = products.search(null, new ProductFilter(null, new BigDecimal("900"), new BigDecimal("1200"),
                "price_asc"), 0).map(ProductView::effectivePrice).getContent();
        assertThat(prices).isNotEmpty().isSorted().allSatisfy(p -> assertThat(p).isBetween(new BigDecimal("900"), new BigDecimal("1200")));
        assertThat(products.search(null, new ProductFilter("%", null, null, null), 0)).isEmpty();
        assertThat(products.search(null, new ProductFilter("MAROON", null, null, null), 0).getContent())
                .extracting(ProductView::name).contains("Maroon Silk Blend Panjabi");
    }

    @Test
    void guestCartCanBeChanged() throws Exception {
        ProductView wallet = product("wallet", "Classic Bifold");
        MockHttpSession session = new MockHttpSession();
        mvc.perform(addWallet(wallet, 2).session(session)).andExpect(redirectedUrl("/product/" + wallet.id()));
        CartOwner guest = new CartOwner(null, (String) session.getAttribute("guestCartToken"));
        Long line = carts.view(guest).lines().getFirst().id();

        mvc.perform(post("/cart/items/" + line).with(csrf()).session(session).param("quantity", "3")).andExpect(redirectedUrl("/cart"));
        assertThat(carts.count(guest)).isEqualTo(3);
        mvc.perform(get("/cart").session(session)).andExpect(content().string(containsString("Classic Bifold")))
                .andExpect(content().string(containsString("৳2,970")));

        // Another guest cannot touch this line.
        mvc.perform(post("/cart/items/" + line + "/remove").with(csrf())).andExpect(redirectedUrl("/cart"));
        assertThat(carts.count(guest)).isEqualTo(3);
        mvc.perform(post("/cart/items/" + line + "/remove").with(csrf()).session(session)).andExpect(redirectedUrl("/cart"));
        assertThat(carts.view(guest).empty()).isTrue();
    }

    @Test
    void guestCartIsMergedOnLogin() throws Exception {
        ProductView wallet = product("wallet", "Slim Card");
        Long userId = customer().getId();
        mvc.perform(addWallet(wallet, 1).with(user(customer())));
        MockHttpSession session = new MockHttpSession();
        mvc.perform(addWallet(wallet, 2).session(session));
        String token = (String) session.getAttribute("guestCartToken");

        mvc.perform(post("/login").with(csrf()).session(session).param("email", EMAIL).param("password", "Customer@12345"))
                .andExpect(redirectedUrl("/"));
        assertThat(carts.count(new CartOwner(userId, null))).isEqualTo(3);
        assertThat(carts.count(new CartOwner(null, token))).isZero();
    }

    @Test
    void checkoutCreatesAnOrder() throws Exception {
        ShopUser customer = customer();
        ProductView fabric = product("panjabi-than-kapor", "Premium White");
        mvc.perform(post("/cart/add").with(csrf()).with(user(customer)).param("productId", fabric.id().toString())
                .param("colour", "White").param("length", "2.5").param("quantity", "2").param("buyNow", "1"))
                .andExpect(redirectedUrl("/checkout"));
        mvc.perform(get("/checkout").with(user(customer))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Cash on Delivery")))
                .andExpect(content().string(containsString("৳1,480")));

        // Missing city: nothing is ordered.
        long before = orders.count();
        mvc.perform(checkout(customer).param("city", "")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Enter the city or district")));
        assertThat(orders.count()).isEqualTo(before);

        mvc.perform(checkout(customer).param("city", "Dhaka")).andExpect(redirectedUrlPattern("/orders/*/confirmation"));
        Order order = orders.findAll().getLast();
        assertThat(order.getTotal()).isEqualByComparingTo("1480");
        assertThat(products.get(fabric.id()).stock()).isEqualByComparingTo(fabric.stock().subtract(new BigDecimal("5")));
        assertThat(carts.view(new CartOwner(customer.getId(), null)).empty()).isTrue();

        String page = "/orders/" + order.getOrderNumber();
        mvc.perform(get(page + "/confirmation").with(user(customer))).andExpect(status().isOk());
        mvc.perform(get("/orders").with(user(customer))).andExpect(content().string(containsString(order.getOrderNumber())));
        ShopUser other = new ShopUser(users.findByEmail("admin@deshibazar.local").orElseThrow());
        mvc.perform(get(page).with(user(other))).andExpect(status().isNotFound());
        mvc.perform(checkout(customer).param("city", "Dhaka")).andExpect(redirectedUrl("/cart"));
        assertThat(orders.count()).isEqualTo(before + 1);
    }

    private static MockHttpServletRequestBuilder checkout(ShopUser customer) {
        return post("/checkout").with(csrf()).with(user(customer)).param("recipientName", "Karim")
                .param("phone", "01712345678").param("address", "Road 1").param("expectedTotal", "1480.00");
    }
}
