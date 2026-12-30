package com.deshibazar.shop.service;

import com.deshibazar.shop.config.DataSeeder;
import com.deshibazar.shop.dto.Views.DashboardView;
import com.deshibazar.shop.entity.OrderStatus;
import com.deshibazar.shop.entity.PaymentStatus;
import com.deshibazar.shop.entity.Role;
import com.deshibazar.shop.entity.SupportRequest;
import com.deshibazar.shop.repository.OrderRepository;
import com.deshibazar.shop.repository.ProductRepository;
import com.deshibazar.shop.repository.SupportRequestRepository;
import com.deshibazar.shop.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final ProductRepository products;
    private final OrderRepository orders;
    private final UserRepository users;
    private final SupportRequestRepository requests;
    private final OrderService orderService;

    public DashboardService(ProductRepository products, OrderRepository orders, UserRepository users,
                            SupportRequestRepository requests, OrderService orderService) {
        this.products = products;
        this.orders = orders;
        this.users = users;
        this.requests = requests;
        this.orderService = orderService;
    }

    public DashboardView dashboard() {
        return new DashboardView(products.count(), orders.count(), users.countByRole(Role.CUSTOMER),
                orders.countByStatus(OrderStatus.PENDING), orders.countByPaymentStatus(PaymentStatus.SUBMITTED),
                requests.countByStatus(SupportRequest.Status.OPEN), users.existsByPasswordHash(DataSeeder.ADMIN_HASH), orderService.adminList(null, 0).items().stream().limit(5).toList());
    }
}
