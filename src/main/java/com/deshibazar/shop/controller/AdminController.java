package com.deshibazar.shop.controller;

import com.deshibazar.shop.dto.Requests;
import com.deshibazar.shop.dto.Views.*;
import com.deshibazar.shop.entity.OrderStatus;
import com.deshibazar.shop.entity.Courier;
import com.deshibazar.shop.entity.ShopSettings;
import com.deshibazar.shop.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final DashboardService dashboardService;
    private final ProductService productService;
    private final CatalogService catalogService;
    private final OrderService orderService;
    private final UserService userService;
    private final ReviewService reviewService;
    private final SupportService supportService;
    private final SettingsService settingsService;
    private final CourierService courierService;

    public AdminController(DashboardService dashboardService, ProductService productService, CatalogService catalogService,
                           OrderService orderService, UserService userService, ReviewService reviewService,
                           SupportService supportService, SettingsService settingsService,
                           CourierService courierService) {
        this.dashboardService = dashboardService;
        this.productService = productService;
        this.catalogService = catalogService;
        this.orderService = orderService;
        this.userService = userService;
        this.reviewService = reviewService;
        this.supportService = supportService;
        this.settingsService = settingsService;
        this.courierService = courierService;
    }

    @GetMapping("/dashboard")
    DashboardView dashboard() {
        return dashboardService.dashboard();
    }

    @PostMapping(path = "/products", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Long> createProduct(@Valid @RequestPart("product") Requests.ProductData product,
                                    @RequestPart(name = "files", required = false) List<MultipartFile> files) {
        return Map.of("id", productService.create(product, files));
    }

    @PutMapping(path = "/products/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    void updateProduct(@PathVariable Long id, @Valid @RequestPart("product") Requests.ProductData product,
                       @RequestPart(name = "files", required = false) List<MultipartFile> files) {
        productService.update(id, product, files);
    }

    @DeleteMapping("/products/{id}")
    void deleteProduct(@PathVariable Long id) {
        productService.delete(id);
    }

    @PostMapping("/types")
    Map<String, Long> addType(@Valid @RequestBody Requests.SubcategoryData data) {
        return Map.of("id", catalogService.addSubcategory(data));
    }

    @PutMapping("/types/{id}")
    void renameType(@PathVariable Long id, @Valid @RequestBody Requests.SubcategoryData data) {
        catalogService.renameSubcategory(id, data.name());
    }

    @DeleteMapping("/types/{id}")
    void deleteType(@PathVariable Long id) {
        catalogService.deleteSubcategory(id);
    }

    @GetMapping("/orders")
    PageView<OrderView> orders(@RequestParam(required = false) OrderStatus status, @RequestParam(defaultValue = "0") int page) {
        return orderService.adminList(status, page);
    }

    @GetMapping("/orders/{id}")
    OrderView order(@PathVariable Long id) {
        return orderService.adminGet(id);
    }

    @PutMapping("/orders/{id}/status")
    OrderView changeStatus(@PathVariable Long id, @Valid @RequestBody Requests.StatusChange data) {
        orderService.changeStatus(id, data.status());
        return orderService.adminGet(id);
    }

    @PutMapping("/orders/{id}/payment")
    OrderView changePayment(@PathVariable Long id, @Valid @RequestBody Requests.PaymentChange data) {
        orderService.changePayment(id, data.status());
        return orderService.adminGet(id);
    }

    @GetMapping("/customers")
    PageView<CustomerView> customers(@RequestParam(defaultValue = "0") int page) {
        return userService.customers(page);
    }

    @GetMapping("/reviews")
    PageView<ReviewView> reviews(@RequestParam(defaultValue = "0") int page) {
        return reviewService.adminList(page);
    }

    @DeleteMapping("/reviews/{id}")
    void deleteReview(@PathVariable Long id) {
        reviewService.delete(id);
    }

    @GetMapping("/support")
    PageView<SupportView> support(@RequestParam(defaultValue = "0") int page) {
        return supportService.adminList(page);
    }

    @PutMapping("/support/{id}")
    void answerSupport(@PathVariable Long id, @Valid @RequestBody Requests.SupportAnswer data) {
        supportService.answer(id, data);
    }

    @GetMapping("/couriers")
    List<Courier> couriers() {
        return courierService.all();
    }

    @PostMapping("/couriers")
    void addCourier(@Valid @RequestBody Requests.CourierData data) {
        courierService.add(data);
    }

    @PutMapping("/couriers/{id}")
    void updateCourier(@PathVariable Long id, @Valid @RequestBody Requests.CourierData data) {
        courierService.update(id, data);
    }

    @DeleteMapping("/couriers/{id}")
    void deleteCourier(@PathVariable Long id) {
        courierService.delete(id);
    }

    @GetMapping("/settings")
    ShopSettings settings() {
        return settingsService.get();
    }

    @PutMapping("/settings")
    ShopSettings updateSettings(@Valid @RequestBody Requests.Settings data) {
        return settingsService.update(data);
    }
}
