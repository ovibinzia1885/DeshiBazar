package com.deshibazar.shop.repository;

import com.deshibazar.shop.entity.SupportRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SupportRequestRepository extends JpaRepository<SupportRequest, Long> {

    List<SupportRequest> findByUserIdOrderByIdDesc(Long userId);

    Page<SupportRequest> findAllByOrderByIdDesc(Pageable pageable);

    long countByStatus(SupportRequest.Status status);

    boolean existsByOrderIdAndProductNameAndTypeAndStatusIn(Long orderId, String productName, SupportRequest.Type type,
                                                            Collection<SupportRequest.Status> statuses);
}
