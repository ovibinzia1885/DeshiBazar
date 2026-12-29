package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.DashboardView;
import com.deshibazar.shop.dto.OrderView;
import com.deshibazar.shop.entity.OrderStatus;
import com.deshibazar.shop.entity.Role;
import com.deshibazar.shop.repository.OrderRepository;
import com.deshibazar.shop.repository.ProductRepository;
import com.deshibazar.shop.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final BigDecimal LOW_STOCK = BigDecimal.TEN;

    private final ProductRepository products;
    private final OrderRepository orders;
    private final UserRepository users;

    public DashboardService(ProductRepository products, OrderRepository orders, UserRepository users) {
        this.products = products;
        this.orders = orders;
        this.users = users;
    }

    public DashboardView dashboard() {
        return new DashboardView(products.count(), orders.count(), users.countByRole(Role.CUSTOMER),
                orders.countByStatus(OrderStatus.PENDING), products.countByStockLessThan(LOW_STOCK),
                orders.findAllByOrderByIdDesc(PageRequest.of(0, 5)).map(OrderView::of).getContent());
    }
}
