package com.deshibazar.shop.repository;

import com.deshibazar.shop.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    interface Rating {
        Long getProductId();

        Double getAverage();

        Long getCount();
    }

    @Query("select r.productId as productId, avg(r.rating) as average, count(r) as count from Review r "
            + "where r.productId in :productIds group by r.productId")
    List<Rating> ratings(Collection<Long> productIds);

    Page<Review> findByProductIdOrderByCreatedAtDesc(Long productId, Pageable pageable);

    Page<Review> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Optional<Review> findByProductIdAndUserId(Long productId, Long userId);

    void deleteByProductId(Long productId);
}
