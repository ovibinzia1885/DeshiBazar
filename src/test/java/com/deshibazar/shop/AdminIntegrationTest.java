package com.deshibazar.shop;

import com.deshibazar.shop.config.ShopUser;
import com.deshibazar.shop.dto.AddToCartForm;
import com.deshibazar.shop.dto.CheckoutForm;
import com.deshibazar.shop.dto.ProductFilter;
import com.deshibazar.shop.dto.ProductView;
import com.deshibazar.shop.entity.OrderStatus;
import com.deshibazar.shop.repository.CategoryRepository;
import com.deshibazar.shop.repository.OrderRepository;
import com.deshibazar.shop.repository.UserRepository;
import com.deshibazar.shop.service.CartOwner;
import com.deshibazar.shop.service.CartService;
import com.deshibazar.shop.service.OrderService;
import com.deshibazar.shop.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@IntegrationTest
class AdminIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ProductService products;
    @Autowired CategoryRepository categories;
    @Autowired UserRepository users;
    @Autowired CartService carts;
    @Autowired OrderService orderService;
    @Autowired OrderRepository orders;

    private RequestPostProcessor as(String name) {
        return user(new ShopUser(users.findByEmail(name + "@deshibazar.local").orElseThrow()));
    }

    private ProductView find(String text) {
        return products.search(null, new ProductFilter(text, null, null, null), 0).getContent().getFirst();
    }

    private MockHttpServletRequestBuilder fields(MockMultipartHttpServletRequestBuilder request, String slug) {
        return request.param("name", "Test item").param("description", "Text").param("price", "500").param("stock", "10")
                .param("colours", "Red, Blue").param("categoryId", categories.findBySlug(slug).orElseThrow().getId().toString())
                .with(csrf()).with(as("admin"));
    }

    @Test
    void customersHaveNoAccess() throws Exception {
        mvc.perform(get("/admin").with(as("customer"))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/products/1/delete").with(csrf()).with(as("customer"))).andExpect(status().isForbidden());
    }

    @Test
    void adminPagesOpen() throws Exception {
        for (String path : new String[]{"/admin", "/admin/products", "/admin/products?q=belt", "/admin/products/new",
                "/admin/products/" + find("Rajshahi").id(), "/admin/orders", "/admin/orders?status=PENDING", "/admin/orders?status=", "/admin/customers"}) {
            mvc.perform(get(path).with(as("admin"))).andExpect(status().isOk());
        }
        mvc.perform(get("/admin/customers").with(as("admin")))
                .andExpect(content().string(containsString("customer@deshibazar.local")));
    }

    @Test
    void productIsCreatedChangedAndDeleted() throws Exception {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(4, 5, BufferedImage.TYPE_INT_RGB), "png", png);
        mvc.perform(fields(multipart("/admin/products").file(new MockMultipartFile("files", "a.exe", "x/y", png.toByteArray())), "wallet"))
                .andExpect(redirectedUrl("/admin/products"));
        ProductView created = find("Test item");
        assertThat(created.colours()).containsExactly("Red", "Blue");
        assertThat(created.mainImage()).matches("/uploads/[0-9a-f-]+\\.png");
        mvc.perform(get(created.mainImage())).andExpect(status().isOk()).andExpect(content().contentType("image/png"));

        mvc.perform(fields(multipart("/admin/products/" + created.id()), "belt").param("sizes", "34, 36")
                .param("discountPrice", "450").param("removeImages", created.mainImage())).andExpect(redirectedUrl("/admin/products"));
        ProductView changed = products.get(created.id());
        assertThat(changed.sizes()).containsExactly("34", "36");
        assertThat(changed.effectivePrice()).isEqualByComparingTo("450");
        assertThat(changed.images()).isEmpty();

        mvc.perform(post("/admin/products/" + created.id() + "/stock").with(csrf()).with(as("admin")).param("stock", "3"));
        assertThat(products.get(created.id()).stock()).isEqualByComparingTo("3");
        mvc.perform(post("/admin/products/" + created.id() + "/stock").with(csrf()).with(as("admin")).param("stock", "-1"));
        assertThat(products.get(created.id()).stock()).isEqualByComparingTo("3");

        // Deleting also works while the product is in somebody's cart.
        carts.add(new CartOwner(null, "guest"), new AddToCartForm(created.id(), "Red", "34", null, 1));
        mvc.perform(post("/admin/products/" + created.id() + "/delete").with(csrf()).with(as("admin"))).andExpect(status().is3xxRedirection());
        mvc.perform(get("/product/" + created.id())).andExpect(status().isNotFound());
    }

    @Test
    void wrongProductDataIsRefused() throws Exception {
        long before = products.adminList(null, 0).getTotalElements();
        mvc.perform(fields(multipart("/admin/products").file(new MockMultipartFile("files", "a.png", "image/png",
                "<script>".getBytes())), "wallet")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Images must be JPEG or PNG")));
        mvc.perform(fields(multipart("/admin/products"), "belt")).andExpect(content().string(containsString("at least one size")));
        mvc.perform(fields(multipart("/admin/products"), "panjabi-than-kapor").param("fabricType", "Silk").param("lengths", "x"))
                .andExpect(content().string(containsString("Lengths must be numbers")));
        mvc.perform(fields(multipart("/admin/products"), "wallet").param("discountPrice", "500"))
                .andExpect(content().string(containsString("must be lower than the price")));
        mvc.perform(multipart("/admin/products").param("price", "abc").with(csrf()).with(as("admin")))
                .andExpect(content().string(containsString("Enter a number")));
        assertThat(products.adminList(null, 0).getTotalElements()).isEqualTo(before);
    }

    @Test
    void orderStatusIsChangedAndCancellingReturnsStock() throws Exception {
        Long customer = users.findByEmail("customer@deshibazar.local").orElseThrow().getId();
        ProductView wallet = find("Trifold");
        carts.add(new CartOwner(customer, null), new AddToCartForm(wallet.id(), "Tan", null, null, 2));
        CheckoutForm form = new CheckoutForm();
        form.setRecipientName("Karim");
        form.setPhone("01712345678");
        form.setAddress("Road 1");
        form.setCity("Dhaka");
        form.setExpectedTotal(new BigDecimal("2780"));
        orderService.place(customer, form);
        Long id = orders.findAll().getLast().getId();
        String page = "/admin/orders/" + id;

        mvc.perform(get(page).with(as("admin"))).andExpect(content().string(containsString("Mark as Confirmed")));
        mvc.perform(post(page + "/status").with(csrf()).with(as("admin")).param("status", "CONFIRMED")).andExpect(redirectedUrl(page));
        assertThat(orderService.adminGet(id).status()).isEqualTo(OrderStatus.CONFIRMED);
        mvc.perform(post(page + "/status").with(csrf()).with(as("admin")).param("status", "DELIVERED"));
        assertThat(orderService.adminGet(id).status()).isEqualTo(OrderStatus.CONFIRMED);
        mvc.perform(post(page + "/status").with(csrf()).with(as("admin")).param("status", "CANCELLED"));
        assertThat(products.get(wallet.id()).stock()).isEqualByComparingTo(wallet.stock());
        mvc.perform(get(page).with(as("admin"))).andExpect(content().string(containsString("This status is final")));
    }
}
