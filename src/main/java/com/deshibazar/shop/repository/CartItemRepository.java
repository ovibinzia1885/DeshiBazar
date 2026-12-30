package com.deshibazar.shop.repository;

import com.deshibazar.shop.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from CartItem i where i.variant.id in :variantIds")
    void deleteByVariantIds(Collection<Long> variantIds);
}
