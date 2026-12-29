package com.deshibazar.shop.dto;

import java.util.List;

public record DashboardView(long products, long orders, long customers, long pendingOrders, long lowStock,
                            List<OrderView> latestOrders) {
}
