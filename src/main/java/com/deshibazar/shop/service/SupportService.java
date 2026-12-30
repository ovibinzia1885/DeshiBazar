package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.Requests.Support;
import com.deshibazar.shop.dto.Requests.SupportAnswer;
import com.deshibazar.shop.dto.Views.PageView;
import com.deshibazar.shop.dto.Views.SupportView;
import com.deshibazar.shop.entity.Order;
import com.deshibazar.shop.entity.OrderStatus;
import com.deshibazar.shop.entity.SupportRequest;
import com.deshibazar.shop.entity.SupportRequest.Status;
import com.deshibazar.shop.entity.SupportRequest.Type;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.OrderRepository;
import com.deshibazar.shop.repository.SupportRequestRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Complaints and returns, always about a product in one of the customer's own orders. */
@Service
@Transactional(readOnly = true)
public class SupportService {

    private final SupportRequestRepository requests;
    private final OrderRepository orders;

    public SupportService(SupportRequestRepository requests, OrderRepository orders) {
        this.requests = requests;
        this.orders = orders;
    }

    public List<SupportView> listOf(Long userId) {
        return requests.findByUserIdOrderByIdDesc(userId).stream().map(SupportView::of).toList();
    }

    @Transactional
    public void create(Long userId, Support data) {
        Order order = orders.findByOrderNumberAndUserId(data.orderNumber().strip().toUpperCase(Locale.ROOT), userId)
                .orElseThrow(() -> new ShopException("orderNumber", "You have no order with this number"));
        if (order.getItems().stream().noneMatch(i -> i.getProductName().equals(data.productName()))) {
            throw new ShopException("productName", "This product is not in the order");
        }
        if (data.type() == Type.RETURN && order.getStatus() != OrderStatus.DELIVERED) {
            throw new ShopException("orderNumber", "Only a delivered order can be returned");
        }
        if (requests.existsByOrderIdAndProductNameAndTypeAndStatusIn(order.getId(), data.productName(), data.type(),
                List.of(Status.OPEN, Status.IN_PROGRESS))) {
            throw new ShopException("You have already sent this request. We are working on it.");
        }
        requests.save(new SupportRequest(data.type(), order, data.productName(), data.reason().strip(),
                data.description().strip(), UserService.normalisePhone(data.phone())));
    }

    public PageView<SupportView> adminList(int page) {
        return PageView.of(requests.findAllByOrderByIdDesc(PageRequest.of(Math.max(page, 0), 20)).map(SupportView::of));
    }

    @Transactional
    public void answer(Long id, SupportAnswer data) {
        requests.findById(id).orElseThrow(() -> new NotFoundException("No request " + id))
                .answer(data.status(), data.answer() == null || data.answer().isBlank() ? null : data.answer().strip());
    }
}
