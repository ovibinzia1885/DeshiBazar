package com.deshibazar.shop.service;

import jakarta.persistence.criteria.Subquery;
import jakarta.persistence.criteria.Root;
import java.util.Arrays;
import com.deshibazar.shop.dto.Requests.ProductData;
import com.deshibazar.shop.dto.Requests.VariantData;
import com.deshibazar.shop.dto.Views.*;
import com.deshibazar.shop.entity.Category;
import com.deshibazar.shop.entity.Product;
import com.deshibazar.shop.entity.ProductType;
import com.deshibazar.shop.entity.ProductVariant;
import com.deshibazar.shop.entity.Subcategory;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.*;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@Transactional(readOnly = true)
public class ProductService {

    public static final String NO_IMAGE = "/images/no-image.svg";
    public static final int PAGE_SIZE = 8;
    private static final List<ProductType> SLIDER_TYPES = List.of(ProductType.PANJABI, ProductType.WALLET, ProductType.BAG);
    private static final int MAX_IMAGES = 8;
    /** Fewer pictures would jump instead of turn. */
    private static final int MIN_SPIN = 8;
    private static final int MAX_SPIN = 36;
    /** "new:0" in the list of images stands for the first uploaded file. */
    private static final String NEW_IMAGE = "new:";

    /** All parts are optional. */
    public record Filter(String category, Long type, String q, BigDecimal min, BigDecimal max, String sort) {
    }

    /** A product that may answer a question, with the number of times it was sold. */
    public record Candidate(ProductCard card, long sold) {
    }

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final CategoryRepository categories;
    private final SubcategoryRepository subcategories;
    private final CartItemRepository cartItems;
    private final ReviewRepository reviews;
    private final OrderRepository orders;
    private final ImageStorageService imageStorage;

    public ProductService(ProductRepository products, ProductVariantRepository variants, CategoryRepository categories,
                          SubcategoryRepository subcategories, CartItemRepository cartItems, ReviewRepository reviews,
                          OrderRepository orders, ImageStorageService imageStorage) {
        this.products = products;
        this.variants = variants;
        this.categories = categories;
        this.subcategories = subcategories;
        this.cartItems = cartItems;
        this.reviews = reviews;
        this.orders = orders;
        this.imageStorage = imageStorage;
    }

    public HomeView home() {
        List<ProductCard> featured = cards(products.findTop10ByFeaturedTrueOrderByIdDesc());
        return new HomeView(cards(slides()), featured);
    }

    public PageView<ProductCard> search(Filter filter, int page) {
        Page<Product> found = products.findAll(matching(filter), PageRequest.of(Math.max(page, 0), PAGE_SIZE));
        return new PageView<>(cards(found.getContent()), found.getNumber(), PAGE_SIZE, found.getTotalElements(), found.getTotalPages());
    }

    /** A panjabi, a wallet, a bag, the next panjabi and so on. */
    private List<Product> slides() {
        List<List<Product>> perType = SLIDER_TYPES.stream().map(products::findTop4ByFeaturedTrueAndCategoryTypeOrderByIdDesc).toList();
        return IntStream.range(0, 4).boxed()
                .flatMap(i -> perType.stream().filter(list -> i < list.size()).map(list -> list.get(i))).toList();
    }

    public ProductDetail get(Long id) {
        Product p = find(id);
        ReviewRepository.Rating rating = ratings(List.of(p)).get(id);
        Subcategory type = p.getSubcategory();
        return new ProductDetail(id, p.getName(), p.getDescription(), p.getPrice(), p.getDiscountPrice(), p.effectivePrice(),
                p.isFeatured(), p.getCategory().getType(), p.getCategory().getId(), p.getCategory().getName(), p.getCategory().getSlug(),
                type == null ? null : type.getId(), type == null ? null : type.getName(), List.copyOf(p.getImages()), List.copyOf(p.getSpinImages()),
                p.getLengths().stream().sorted().map(ProductService::plain).toList(),
                p.getVariants().stream().map(v -> new VariantView(v.getId(), v.getColour(), v.getSize(), plain(v.getStock()))).toList(),
                rating == null ? 0 : rating.getAverage(), rating == null ? 0 : rating.getCount());
    }

    public List<ProductCard> related(Long id) {
        return cards(products.findTop4ByCategoryIdAndIdNotOrderByIdDesc(find(id).getCategory().getId(), id));
    }

    /** Products that contain at least one of the words, in stock first. */
    public List<Candidate> candidates(List<String> words, int limit) {
        Specification<Product> any = (root, query, cb) -> cb.or(words.stream()
                .map(w -> matching(new Filter(null, null, w, null, null, null)).toPredicate(root, query, cb)).toArray(Predicate[]::new));
        List<Product> found = products.findAll(any, PageRequest.of(0, limit)).getContent();
        if (found.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> sold = orders.soldCounts(found.stream().map(Product::getId).toList()).stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> ((Number) row[1]).longValue()));
        return cards(found).stream().map(c -> new Candidate(c, sold.getOrDefault(c.id(), 0L))).toList();
    }

    private List<ProductCard> cards(List<Product> list) {
        Map<Long, ReviewRepository.Rating> ratings = ratings(list);
        return list.stream().map(p -> {
            ReviewRepository.Rating rating = ratings.get(p.getId());
            boolean inStock = p.getVariants().stream().anyMatch(v -> v.getStock().compareTo(p.smallestAmount()) >= 0);
            BigDecimal stock = p.getVariants().stream().map(ProductVariant::getStock).reduce(BigDecimal.ZERO, BigDecimal::add);
            String text = p.getDescription();
            return new ProductCard(p.getId(), p.getName(), mainImage(p), p.getPrice(), p.getDiscountPrice(), p.effectivePrice(),
                    p.getCategory().getType().soldByYard(), inStock, rating == null ? 0 : rating.getAverage(),
                    rating == null ? 0 : rating.getCount(), p.getCategory().getName(),
                    p.getSubcategory() == null ? null : p.getSubcategory().getName(), plain(stock),
                    text.length() > 160 ? text.substring(0, 160) : text);
        }).toList();
    }

    private Map<Long, ReviewRepository.Rating> ratings(List<Product> list) {
        return list.isEmpty() ? Map.of() : reviews.ratings(list.stream().map(Product::getId).toList()).stream()
                .collect(Collectors.toMap(ReviewRepository.Rating::getProductId, Function.identity()));
    }

    static String mainImage(Product product) {
        return product.getImages().isEmpty() ? NO_IMAGE : product.getImages().getFirst();
    }

    /** 3.00 becomes 3 and 2.50 becomes 2.5. */
    static BigDecimal plain(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }

    private static Specification<Product> matching(Filter filter) {
        return (root, query, cb) -> {
            Expression<BigDecimal> price = cb.coalesce(root.get("discountPrice"), root.get("price"));
            List<Predicate> where = new ArrayList<>();
            if (filter.category() != null && !filter.category().isBlank()) {
                where.add(cb.equal(root.get("category").get("slug"), filter.category()));
            }
            if (filter.type() != null) {
                where.add(cb.equal(root.get("subcategory").get("id"), filter.type()));
            }
            List<String> words = filter.q() == null ? List.of() : Arrays.stream(filter.q().toLowerCase(Locale.ROOT).split("\\s+"))
                    .filter(w -> !w.isEmpty()).distinct().limit(8).map(ProductService::contains).toList();
            if (!words.isEmpty()) {
                Expression<String> name = cb.lower(root.get("name"));
                Expression<String> type = cb.lower(root.join("subcategory", JoinType.LEFT).get("name"));
                // Every word must be a part of something, in any order: "blu pan" finds the Royal Blue Panjabi.
                for (String word : words) {
                    Subquery<Long> colour = query.subquery(Long.class);
                    Root<ProductVariant> variant = colour.from(ProductVariant.class);
                    colour.select(variant.get("id")).where(cb.equal(variant.get("product"), root),
                            cb.greaterThan(variant.get("stock"), BigDecimal.ZERO), cb.like(cb.lower(variant.get("colour")), word, '\\'));
                    where.add(cb.or(cb.like(name, word, '\\'), cb.like(type, word, '\\'),
                            cb.like(cb.lower(root.get("category").get("name")), word, '\\'),
                            cb.like(cb.lower(root.get("description")), word, '\\'), cb.exists(colour)));
                }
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

    /** The LIKE pattern for a text that contains the word. */
    private static String contains(String word) {
        return "%" + word.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    // ---- Admin ----

    @Transactional
    public Long create(ProductData data, List<MultipartFile> files) {
        Product product = new Product();
        apply(product, data, checkVariants(data), files);
        return products.save(product).getId();
    }

    @Transactional
    public void update(Long id, ProductData data, List<MultipartFile> files) {
        find(id);
        Map<String, VariantData> wanted = checkVariants(data);
        List<Long> removed = variants.lockByProductId(id).stream().filter(v -> !wanted.containsKey(key(v.getColour(), v.getSize())))
                .map(ProductVariant::getId).toList();
        if (!removed.isEmpty()) {
            cartItems.deleteByVariantIds(removed);
        }
        apply(find(id), data, wanted, files);
    }

    /** Also takes the product out of all carts and deletes its reviews. Orders keep their own copy. */
    @Transactional
    public void delete(Long id) {
        find(id);
        cartItems.deleteByVariantIds(variants.lockByProductId(id).stream().map(ProductVariant::getId).toList());
        reviews.deleteByProductId(id);
        products.deleteById(id);
    }

    private void apply(Product product, ProductData data, Map<String, VariantData> wanted, List<MultipartFile> files) {
        Category category = categories.findById(data.categoryId()).orElseThrow();
        Subcategory type = subcategories.findById(data.subcategoryId())
                .filter(s -> s.getCategory().getId().equals(category.getId()))
                .orElseThrow(() -> new ShopException("subcategoryId", "Choose a type of this category"));
        if (data.discountPrice() != null && data.discountPrice().compareTo(data.price()) >= 0) {
            throw new ShopException("discountPrice", "Discount price must be lower than the price");
        }
        List<BigDecimal> lengths = List.of();
        if (category.getType().soldByYard()) {
            lengths = data.lengths() == null ? List.of() : new ArrayList<>(new TreeSet<>(data.lengths()));
            if (lengths.isEmpty()) {
                throw new ShopException("lengths", "Enter at least one length in gaj, for example 2.5, 3");
            }
        }
        List<MultipartFile> uploads = files == null ? List.of() : files.stream().filter(f -> !f.isEmpty()).toList();
        List<String> newNames = IntStream.range(0, uploads.size()).mapToObj(i -> NEW_IMAGE + i).toList();
        List<String> order = known(data.images(), newNames, product.getImages());
        List<String> spin = known(data.spinImages(), newNames, product.getSpinImages());
        newNames.stream().filter(name -> !order.contains(name) && !spin.contains(name)).forEach(order::add);
        if (order.size() > MAX_IMAGES) {
            throw new ShopException("images", "A product can have up to " + MAX_IMAGES + " images");
        }
        if (!spin.isEmpty() && (spin.size() < MIN_SPIN || spin.size() > MAX_SPIN)) {
            throw new ShopException("spinImages", "A 360° view needs " + MIN_SPIN + " to " + MAX_SPIN + " pictures");
        }
        List<String> stored = imageStorage.storeAll(uploads);
        UnaryOperator<String> url = image -> newNames.contains(image) ? stored.get(newNames.indexOf(image)) : image;

        product.setCategory(category);
        product.setSubcategory(type);
        product.setName(data.name().strip());
        product.setDescription(data.description().strip());
        product.setPrice(data.price());
        product.setDiscountPrice(data.discountPrice());
        product.setFeatured(data.featured());
        replace(product.getImages(), order.stream().map(url).toList());
        replace(product.getSpinImages(), spin.stream().map(url).toList());
        replace(product.getLengths(), lengths);

        Map<String, ProductVariant> existing = product.getVariants().stream()
                .collect(Collectors.toMap(v -> key(v.getColour(), v.getSize()), Function.identity()));
        product.getVariants().removeIf(v -> !wanted.containsKey(key(v.getColour(), v.getSize())));
        wanted.forEach((key, v) -> {
            if (existing.containsKey(key)) {
                existing.get(key).setStock(v.stock());
            } else {
                product.getVariants().add(new ProductVariant(product, text(v.colour()), text(v.size()), v.stock()));
            }
        });
    }

    /** The wanted images without repeats, and without any that is neither uploaded now nor already at this product. */
    private static List<String> known(List<String> wanted, List<String> uploaded, List<String> current) {
        List<String> result = new ArrayList<>(new LinkedHashSet<>(wanted == null ? List.of() : wanted));
        result.removeIf(image -> !uploaded.contains(image) && !current.contains(image));
        return result;
    }

    private static <T> void replace(List<T> list, List<T> values) {
        if (!list.equals(values)) {
            list.clear();
            list.addAll(values);
        }
    }

    /** The colour and size rows by key. */
    private Map<String, VariantData> checkVariants(ProductData data) {
        ProductType type = categories.findById(data.categoryId())
                .orElseThrow(() -> new ShopException("categoryId", "Choose a category")).getType();
        Map<String, VariantData> rows = new LinkedHashMap<>();
        for (VariantData v : data.variants()) {
            if (type.hasSizes() == text(v.size()).isEmpty()) {
                throw new ShopException("variants", type.hasSizes() ? "Every row needs a size" : "This category has no sizes");
            }
            if (!type.soldByYard() && v.stock().stripTrailingZeros().scale() > 0) {
                throw new ShopException("variants", "Stock of this product must be a whole number");
            }
            if (rows.put(key(v.colour(), v.size()), v) != null) {
                throw new ShopException("variants", "The same colour and size is listed twice");
            }
        }
        if (rows.size() > 1 && data.variants().stream().map(v -> text(v.colour()).isEmpty()).distinct().count() > 1) {
            throw new ShopException("variants", "Give every row a colour, or none of them");
        }
        return rows;
    }

    private static String key(String colour, String size) {
        return text(colour) + "|" + text(size);
    }

    private static String text(String value) {
        return value == null ? "" : value.strip();
    }

    private Product find(Long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("No product " + id));
    }
}
