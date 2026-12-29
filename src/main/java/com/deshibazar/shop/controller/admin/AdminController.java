package com.deshibazar.shop.controller.admin;

import com.deshibazar.shop.entity.OrderStatus;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.service.DashboardService;
import com.deshibazar.shop.service.OrderService;
import com.deshibazar.shop.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DashboardService dashboardService;
    private final OrderService orderService;
    private final UserService userService;

    public AdminController(DashboardService dashboardService, OrderService orderService, UserService userService) {
        this.dashboardService = dashboardService;
        this.orderService = orderService;
        this.userService = userService;
    }

    @GetMapping
    String dashboard(Model model) {
        model.addAttribute("dashboard", dashboardService.dashboard());
        return "admin/dashboard";
    }

    @GetMapping("/orders")
    String orders(@RequestParam(required = false) OrderStatus status, @RequestParam(defaultValue = "0") int page,
                  Model model) {
        model.addAttribute("orders", orderService.adminList(status, page));
        model.addAttribute("status", status);
        model.addAttribute("statuses", OrderStatus.values());
        return "admin/orders";
    }

    @GetMapping("/orders/{id}")
    String order(@PathVariable Long id, Model model) {
        model.addAttribute("order", orderService.adminGet(id));
        return "admin/order";
    }

    @PostMapping("/orders/{id}/status")
    String changeStatus(@PathVariable Long id, @RequestParam OrderStatus status, RedirectAttributes redirect) {
        try {
            orderService.changeStatus(id, status);
            redirect.addFlashAttribute("success", "The order is now " + status.getLabel());
        } catch (ShopException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/orders/" + id;
    }

    @GetMapping("/customers")
    String customers(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("customers", userService.customers(page));
        return "admin/customers";
    }
}
