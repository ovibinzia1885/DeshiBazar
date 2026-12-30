package com.deshibazar.shop.repository;

import com.deshibazar.shop.entity.Order;
import com.deshibazar.shop.entity.OrderStatus;
import com.deshibazar.shop.entity.PaymentMethod;
import com.deshibazar.shop.entity.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);

    Optional<Order> findByOrderNumberAndUserId(String orderNumber, Long userId);

    Page<Order> findAllByOrderByIdDesc(Pageable pageable);

    Page<Order> findByStatusOrderByIdDesc(OrderStatus status, Pageable pageable);

    long countByStatus(OrderStatus status);

    long countByPaymentStatus(PaymentStatus status);

    boolean existsByPaymentMethodAndTransactionId(PaymentMethod method, String transactionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> lockById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.orderNumber = :number and o.user.id = :userId")
    Optional<Order> lockByNumber(String number, Long userId);

    @Query("select count(i) > 0 from OrderItem i where i.productId = :productId and i.order.user.id = :userId "
            + "and i.order.status = com.deshibazar.shop.entity.OrderStatus.DELIVERED")
    boolean hasReceived(Long userId, Long productId);

    /** Product id and how many times it was sold. */
    @Query("select i.productId, sum(i.quantity) from OrderItem i where i.productId in :productIds "
            + "and i.order.status <> com.deshibazar.shop.entity.OrderStatus.CANCELLED group by i.productId")
    List<Object[]> soldCounts(Collection<Long> productIds);
}
