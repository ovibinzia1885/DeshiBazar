package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.Requests.ReviewData;
import com.deshibazar.shop.dto.Views.PageView;
import com.deshibazar.shop.dto.Views.ReviewView;
import com.deshibazar.shop.dto.Views.ReviewsView;
import com.deshibazar.shop.entity.Product;
import com.deshibazar.shop.entity.Review;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.OrderRepository;
import com.deshibazar.shop.repository.ProductRepository;
import com.deshibazar.shop.repository.ReviewRepository;
import com.deshibazar.shop.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Only customers who received a product can review it, once per product. */
@Service
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviews;
    private final ProductRepository products;
    private final OrderRepository orders;
    private final UserRepository users;

    public ReviewService(ReviewRepository reviews, ProductRepository products, OrderRepository orders, UserRepository users) {
        this.reviews = reviews;
        this.products = products;
        this.orders = orders;
        this.users = users;
    }

    /** userId is null for a guest. */
    public ReviewsView list(Long productId, Long userId, int page) {
        PageView<ReviewView> found = views(reviews.findByProductIdOrderByCreatedAtDesc(productId, PageRequest.of(Math.max(page, 0), 5)));
        List<ReviewRepository.Rating> rating = reviews.ratings(List.of(productId));
        ReviewView mine = userId == null ? null : reviews.findByProductIdAndUserId(productId, userId).map(r -> view(r, null)).orElse(null);
        return new ReviewsView(rating.isEmpty() ? 0 : rating.getFirst().getAverage(), found.total(), found, mine,
                userId != null && orders.hasReceived(userId, productId));
    }

    /** Writes the user's review, or changes the one that is there. */
    @Transactional
    public void save(Long productId, Long userId, ReviewData data) {
        if (!products.existsById(productId)) {
            throw new NotFoundException("No product " + productId);
        }
        if (!orders.hasReceived(userId, productId)) {
            throw new ShopException("You can review this product after you have received it");
        }
        Review review = reviews.findByProductIdAndUserId(productId, userId)
                .orElseGet(() -> new Review(productId, users.getReferenceById(userId)));
        review.update(data.rating(), data.comment().strip());
        reviews.save(review);
    }

    public PageView<ReviewView> adminList(int page) {
        return views(reviews.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), 20)));
    }

    @Transactional
    public void delete(Long id) {
        reviews.delete(reviews.findById(id).orElseThrow(() -> new NotFoundException("No review " + id)));
    }

    private PageView<ReviewView> views(Page<Review> page) {
        Map<Long, String> names = products.findAllById(page.map(Review::getProductId).toSet()).stream()
                .collect(Collectors.toMap(Product::getId, Product::getName));
        return PageView.of(page.map(r -> view(r, names.get(r.getProductId()))));
    }

    private static ReviewView view(Review r, String productName) {
        return new ReviewView(r.getId(), r.getProductId(), productName, r.getUser().getName(), r.getRating(), r.getComment(), r.getCreatedAt());
    }
}
