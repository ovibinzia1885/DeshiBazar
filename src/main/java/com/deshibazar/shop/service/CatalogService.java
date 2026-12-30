package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.Districts;
import com.deshibazar.shop.dto.Requests;
import com.deshibazar.shop.dto.Views.*;
import com.deshibazar.shop.entity.Category;
import com.deshibazar.shop.entity.ShopSettings;
import com.deshibazar.shop.entity.Subcategory;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.CategoryRepository;
import com.deshibazar.shop.repository.ProductRepository;
import com.deshibazar.shop.repository.SubcategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Categories with their types, and what the shop needs on every page. */
@Service
@Transactional(readOnly = true)
public class CatalogService {

    private final CategoryRepository categories;
    private final SubcategoryRepository subcategories;
    private final ProductRepository products;
    private final SettingsService settingsService;
    private final CourierService courierService;

    public CatalogService(CategoryRepository categories, SubcategoryRepository subcategories, ProductRepository products,
                          SettingsService settingsService, CourierService courierService) {
        this.categories = categories;
        this.subcategories = subcategories;
        this.products = products;
        this.settingsService = settingsService;
        this.courierService = courierService;
    }

    public CatalogView catalog() {
        ShopSettings s = settingsService.get();
        return new CatalogView(categories(), Districts.ALL, s.getDeliveryInsideDhaka(), s.getDeliveryOutsideDhaka(),
                s.getOnlineChargePercent(), settingsService.paymentOptions(), courierService.active());
    }

    private List<CategoryView> categories() {
        Map<Long, Long> counts = products.countBySubcategory().stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
        Map<Long, List<SubcategoryView>> types = subcategories.findAllByOrderByName().stream()
                .collect(Collectors.groupingBy(s -> s.getCategory().getId(), Collectors.mapping(
                        s -> new SubcategoryView(s.getId(), s.getName(), counts.getOrDefault(s.getId(), 0L)), Collectors.toList())));
        return categories.findAllByOrderById().stream().map(c -> new CategoryView(c.getId(), c.getName(), c.getSlug(),
                c.getType(), c.getImageUrl(), types.getOrDefault(c.getId(), List.of()))).toList();
    }

    @Transactional
    public Long addSubcategory(Requests.SubcategoryData data) {
        Category category = categories.findById(data.categoryId())
                .orElseThrow(() -> new ShopException("categoryId", "Choose a category"));
        checkName(category.getId(), data.name());
        return subcategories.save(new Subcategory(category, data.name().strip())).getId();
    }

    @Transactional
    public void renameSubcategory(Long id, String name) {
        Subcategory subcategory = find(id);
        if (!subcategory.getName().equalsIgnoreCase(name.strip())) {
            checkName(subcategory.getCategory().getId(), name);
        }
        subcategory.setName(name.strip());
    }

    @Transactional
    public void deleteSubcategory(Long id) {
        Subcategory subcategory = find(id);
        if (products.existsBySubcategoryId(id)) {
            throw new ShopException("This type still has products. Move them to another type first.");
        }
        subcategories.delete(subcategory);
    }

    private void checkName(Long categoryId, String name) {
        if (subcategories.existsByCategoryIdAndNameIgnoreCase(categoryId, name.strip())) {
            throw new ShopException("name", "This type already exists");
        }
    }

    private Subcategory find(Long id) {
        return subcategories.findById(id).orElseThrow(() -> new NotFoundException("No type " + id));
    }
}
