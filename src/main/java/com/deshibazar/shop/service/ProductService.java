package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.ProductFilter;
import com.deshibazar.shop.dto.ProductForm;
import com.deshibazar.shop.dto.ProductView;
import com.deshibazar.shop.entity.Category;
import com.deshibazar.shop.entity.Product;
import com.deshibazar.shop.entity.ProductType;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.CartItemRepository;
import com.deshibazar.shop.repository.CategoryRepository;
import com.deshibazar.shop.repository.ProductRepository;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProductService {

    public static final int PAGE_SIZE = 8;
    private static final int MAX_IMAGES = 6;

    private final ProductRepository products;
    private final CategoryRepository categories;
    private final CartItemRepository cartItems;
    private final ImageStorageService imageStorage;

    public ProductService(ProductRepository products, CategoryRepository categories, CartItemRepository cartItems,
                          ImageStorageService imageStorage) {
        this.products = products;
        this.categories = categories;
        this.cartItems = cartItems;
        this.imageStorage = imageStorage;
    }

    public List<Category> categories() {
        return categories.findAllByOrderById();
    }

    public Category categoryBySlug(String slug) {
        return categories.findBySlug(slug).orElseThrow(() -> new NotFoundException("No category " + slug));
    }

    public ProductView get(Long id) {
        return ProductView.of(find(id));
    }

    public List<ProductView> featured() {
        return products.findTop8ByFeaturedTrueOrderByIdDesc().stream().map(ProductView::of).toList();
    }

    public List<ProductView> related(Long productId) {
        Product product = find(productId);
        return products.findTop4ByCategoryIdAndIdNotOrderByIdDesc(product.getCategory().getId(), productId)
                .stream().map(ProductView::of).toList();
    }

    /** Products of one category, or of all categories when categoryId is null. */
    public Page<ProductView> search(Long categoryId, ProductFilter filter, int page) {
        return products.findAll(matching(categoryId, filter), PageRequest.of(Math.max(page, 0), PAGE_SIZE))
                .map(ProductView::of);
    }

    private static Specification<Product> matching(Long categoryId, ProductFilter filter) {
        return (root, query, cb) -> {
            Expression<BigDecimal> price = cb.coalesce(root.get("discountPrice"), root.get("price"));
            List<Predicate> where = new ArrayList<>();
            if (categoryId != null) {
                where.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (filter.q() != null && !filter.q().isBlank()) {
                String text = filter.q().strip().toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
                String pattern = "%" + text + "%";
                where.add(cb.or(cb.like(cb.lower(root.get("name")), pattern, '\\'),
                        cb.like(cb.lower(root.get("description")), pattern, '\\'),
                        cb.like(cb.lower(root.get("fabricType")), pattern, '\\')));
            }
            if (filter.min() != null) {
                where.add(cb.greaterThanOrEqualTo(price, filter.min()));
            }
            if (filter.max() != null) {
                where.add(cb.lessThanOrEqualTo(price, filter.max()));
            }
            if (query.getResultType() == Product.class) {
                Order order = switch (filter.sort() == null ? "" : filter.sort()) {
                    case "price_asc" -> cb.asc(price);
                    case "price_desc" -> cb.desc(price);
                    case "name" -> cb.asc(root.get("name"));
                    default -> cb.desc(root.get("createdAt"));
                };
                query.orderBy(order, cb.desc(root.get("id")));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
    }

    // ---- Admin ----

    public Page<ProductView> adminList(String q, int page) {
        return products.findAll(matching(null, new ProductFilter(q, null, null, null)),
                PageRequest.of(Math.max(page, 0), 15, Sort.unsorted())).map(ProductView::of);
    }

    public ProductForm form(Long id) {
        Product p = find(id);
        ProductForm form = new ProductForm();
        form.setName(p.getName());
        form.setDescription(p.getDescription());
        form.setCategoryId(p.getCategory().getId());
        form.setPrice(p.getPrice());
        form.setDiscountPrice(p.getDiscountPrice());
        form.setStock(ProductView.plain(p.getStock()));
        form.setFabricType(p.getFabricType());
        form.setColours(String.join(", ", p.getColours()));
        form.setSizes(String.join(", ", p.getSizes()));
        form.setLengths(p.getLengths().stream().map(l -> ProductView.plain(l).toPlainString())
                .collect(Collectors.joining(", ")));
        form.setFeatured(p.isFeatured());
        return form;
    }

    @Transactional
    public Long create(ProductForm form, List<MultipartFile> files) {
        Product product = new Product();
        apply(product, form, files);
        return products.save(product).getId();
    }

    @Transactional
    public void update(Long id, ProductForm form, List<MultipartFile> files) {
        apply(lock(id), form, files);
    }

    @Transactional
    public void updateStock(Long id, BigDecimal stock) {
        Product product = lock(id);
        if (stock == null || stock.signum() < 0 || stock.compareTo(new BigDecimal("999999")) > 0) {
            throw new ShopException("stock", "Stock must be between 0 and 999999");
        }
        checkWholePieces(product.getCategory().getType(), stock);
        product.setStock(stock);
    }

    /** Also takes the product out of all carts. Orders keep their own copy of what was bought. */
    @Transactional
    public void delete(Long id) {
        Product product = lock(id);
        cartItems.deleteByProductId(id);
        products.delete(product);
    }

    private void apply(Product product, ProductForm form, List<MultipartFile> files) {
        Category category = categories.findById(form.getCategoryId())
                .orElseThrow(() -> new ShopException("categoryId", "Choose a category"));
        ProductType type = category.getType();
        if (form.getDiscountPrice() != null && form.getDiscountPrice().compareTo(form.getPrice()) >= 0) {
            throw new ShopException("discountPrice", "Discount price must be lower than the price");
        }
        checkWholePieces(type, form.getStock());

        List<String> colours = split("colours", form.getColours(), 40);
        List<String> sizes = type.hasSizes() ? split("sizes", form.getSizes(), 20) : List.of();
        List<BigDecimal> lengths = type.soldByYard() ? parseLengths(form.getLengths()) : List.of();
        if (type.hasSizes() && sizes.isEmpty()) {
            throw new ShopException("sizes", "Enter at least one size, for example S, M, L");
        }
        if (type.soldByYard() && lengths.isEmpty()) {
            throw new ShopException("lengths", "Enter at least one length in gaj, for example 2.5, 3");
        }
        if (type.soldByYard() && (form.getFabricType() == null || form.getFabricType().isBlank())) {
            throw new ShopException("fabricType", "Enter the fabric type, for example Cotton");
        }

        List<String> images = new ArrayList<>(product.getImages());
        images.removeAll(form.getRemoveImages());
        List<MultipartFile> uploads = files == null ? List.of()
                : files.stream().filter(Objects::nonNull).filter(f -> !f.isEmpty()).toList();
        if (images.size() + uploads.size() > MAX_IMAGES) {
            throw new ShopException("removeImages", "A product can have up to " + MAX_IMAGES + " images");
        }
        images.addAll(imageStorage.storeAll(uploads));

        product.setCategory(category);
        product.setName(form.getName().strip());
        product.setDescription(form.getDescription().strip());
        product.setPrice(form.getPrice());
        product.setDiscountPrice(form.getDiscountPrice());
        product.setStock(form.getStock());
        product.setFabricType(type.soldByYard() ? form.getFabricType().strip() : null);
        product.setFeatured(form.isFeatured());
        product.replaceOptions(colours, sizes, lengths);
        product.getImages().clear();
        product.getImages().addAll(images);
    }

    private static void checkWholePieces(ProductType type, BigDecimal stock) {
        if (!type.soldByYard() && stock.stripTrailingZeros().scale() > 0) {
            throw new ShopException("stock", "Stock of this product must be a whole number");
        }
    }

    private static List<String> split(String field, String text, int maxLength) {
        if (text == null) {
            return List.of();
        }
        List<String> parts = Arrays.stream(text.split(",")).map(String::strip).filter(s -> !s.isEmpty()).distinct().toList();
        if (parts.stream().anyMatch(s -> s.length() > maxLength)) {
            throw new ShopException(field, "Each entry can have up to " + maxLength + " characters");
        }
        return parts;
    }

    private static List<BigDecimal> parseLengths(String text) {
        List<BigDecimal> lengths = new ArrayList<>();
        for (String part : split("lengths", text, 10)) {
            if (!part.matches("\\d{1,2}(\\.\\d{1,2})?") || new BigDecimal(part).signum() == 0) {
                throw new ShopException("lengths", "Lengths must be numbers above 0 and below 100, for example 2.5, 3");
            }
            BigDecimal length = new BigDecimal(part);
            if (lengths.stream().noneMatch(l -> l.compareTo(length) == 0)) {
                lengths.add(length);
            }
        }
        return lengths;
    }

    private Product find(Long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("No product " + id));
    }

    private Product lock(Long id) {
        return products.lockAllById(List.of(id)).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("No product " + id));
    }
}
