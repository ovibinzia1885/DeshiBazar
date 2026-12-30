package com.deshibazar.shop.repository;

import com.deshibazar.shop.entity.Courier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourierRepository extends JpaRepository<Courier, Long> {

    List<Courier> findAllByOrderByName();

    List<Courier> findByActiveTrueOrderByName();

    Optional<Courier> findByNameIgnoreCase(String name);
}
