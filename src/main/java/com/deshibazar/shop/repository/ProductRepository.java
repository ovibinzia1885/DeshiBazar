package com.deshibazar.shop.repository;

import com.deshibazar.shop.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    List<Product> findTop8ByFeaturedTrueOrderByIdDesc();

    List<Product> findTop4ByCategoryIdAndIdNotOrderByIdDesc(Long categoryId, Long id);

    long countByStockLessThan(BigDecimal limit);

    /** Locks the rows, always in the same order, so that two orders cannot sell the same stock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id in :ids order by p.id")
    List<Product> lockAllById(Collection<Long> ids);
}
