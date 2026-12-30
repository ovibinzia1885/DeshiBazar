package com.deshibazar.shop.repository;

import com.deshibazar.shop.entity.Product;
import com.deshibazar.shop.entity.ProductType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    List<Product> findTop10ByFeaturedTrueOrderByIdDesc();

    List<Product> findTop4ByFeaturedTrueAndCategoryTypeOrderByIdDesc(ProductType type);

    List<Product> findTop5ByCategoryIdAndIdNotOrderByIdDesc(Long categoryId, Long id);

    /** Subcategory id and how many products it has. */
    @Query("select p.subcategory.id, count(p) from Product p where p.subcategory is not null group by p.subcategory.id")
    List<Object[]> countBySubcategory();

    boolean existsBySubcategoryId(Long subcategoryId);
}
