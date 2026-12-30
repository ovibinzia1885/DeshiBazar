package com.deshibazar.shop.repository;

import com.deshibazar.shop.entity.Subcategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubcategoryRepository extends JpaRepository<Subcategory, Long> {

    List<Subcategory> findAllByOrderByName();

    boolean existsByCategoryIdAndNameIgnoreCase(Long categoryId, String name);
}
