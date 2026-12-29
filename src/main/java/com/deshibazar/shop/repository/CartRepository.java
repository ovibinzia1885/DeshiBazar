package com.deshibazar.shop.repository;

import com.deshibazar.shop.entity.Cart;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {

    Optional<Cart> findByUserId(Long userId);

    Optional<Cart> findByGuestToken(String guestToken);

    /** Locked at checkout, so that pressing the button twice gives one order. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.user.id = :userId")
    Optional<Cart> lockByUserId(Long userId);

    @Query("select coalesce(sum(i.quantity), 0) from CartItem i where i.cart.user.id = :userId")
    long countItemsByUserId(Long userId);

    @Query("select coalesce(sum(i.quantity), 0) from CartItem i where i.cart.guestToken = :token")
    long countItemsByGuestToken(String token);

    List<Cart> findByUserIsNullAndUpdatedAtBefore(Instant time);
}
