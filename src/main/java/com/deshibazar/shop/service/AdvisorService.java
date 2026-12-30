package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.Views.AdviceView;
import com.deshibazar.shop.dto.Views.ProductCard;
import com.deshibazar.shop.service.ProductService.Candidate;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Tells which product is the best for what the customer typed. Without AI the shop's own ranking answers. */
@Service
public class AdvisorService {

    private static final int MAX_CANDIDATES = 12;

    private final ProductService productService;
    private final AiAdvisor ai;

    public AdvisorService(ProductService productService, AiAdvisor ai) {
        this.productService = productService;
        this.ai = ai;
    }

    /** caller identifies who asks, to limit how often one person can use the paid AI service. */
    public AdviceView advise(String question, String caller) {
        List<String> words = Arrays.stream(question.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{M}\\p{N}]+"))
                .map(w -> w.length() > 4 && w.endsWith("s") ? w.substring(0, w.length() - 1) : w)
                .filter(w -> w.length() > 2).distinct().limit(10).toList();
        List<Candidate> ranked = words.isEmpty() ? List.of() : rank(productService.candidates(words, 60), words);
        if (ranked.isEmpty()) {
            return new AdviceView(false, "We found no product for this. Try a product name, for example \"silk\" or \"belt\".", null, List.of());
        }
        Map<Long, ProductCard> byId = ranked.stream().map(Candidate::card).collect(Collectors.toMap(ProductCard::id, Function.identity()));
        return ai.choose(question, ranked, caller)
                .filter(c -> byId.containsKey(c.bestProductId()))
                .map(c -> new AdviceView(true, c.reason(), byId.get(c.bestProductId()), c.otherProductIds().stream()
                        .filter(id -> id != c.bestProductId()).distinct().map(byId::get).filter(Objects::nonNull).limit(3).toList()))
                .orElseGet(() -> new AdviceView(false, explain(ranked.getFirst()), ranked.getFirst().card(),
                        ranked.stream().skip(1).limit(3).map(Candidate::card).toList()));
    }

    private static List<Candidate> rank(List<Candidate> found, List<String> words) {
        List<Candidate> available = found.stream().filter(c -> c.card().inStock()).toList();
        return (available.isEmpty() ? found : available).stream()
                .sorted(Comparator.comparingDouble((Candidate c) -> score(c, words)).reversed())
                .limit(MAX_CANDIDATES).toList();
    }

    static double score(Candidate c, List<String> words) {
        ProductCard p = c.card();
        String name = p.name().toLowerCase(Locale.ROOT);
        String type = Stream.of(p.categoryName(), p.subcategoryName()).filter(Objects::nonNull)
                .collect(Collectors.joining(" ")).toLowerCase(Locale.ROOT);
        double match = words.stream().mapToDouble(w -> (name.contains(w) ? 2 : 0) + (type.contains(w) ? 1 : 0)
                + (p.summary().toLowerCase(Locale.ROOT).contains(w) ? 0.5 : 0)).sum();
        // A few good reviews count less than many: every product starts with three reviews of 3.5 stars.
        double rating = (p.rating() * p.reviews() + 3.5 * 3) / (p.reviews() + 3);
        return match * 3 + rating + Math.log1p(c.sold()) * 0.4 + discountPercent(p) / 50.0;
    }

    private static String explain(Candidate c) {
        ProductCard p = c.card();
        StringBuilder text = new StringBuilder("This is the best match for your search");
        if (p.reviews() > 0) {
            text.append(String.format(Locale.ENGLISH, ", rated %.1f of 5 by %d customer%s", p.rating(), p.reviews(), p.reviews() == 1 ? "" : "s"));
        }
        if (c.sold() > 0) {
            text.append(", sold ").append(c.sold()).append(" times");
        }
        if (discountPercent(p) > 0) {
            text.append(", ").append(discountPercent(p)).append("% off now");
        }
        return text.append(p.inStock() ? ", and in stock." : ", but out of stock right now.").toString();
    }

    private static long discountPercent(ProductCard p) {
        return p.discountPrice() == null ? 0
                : Math.round(100 - p.discountPrice().doubleValue() * 100 / p.price().doubleValue());
    }
}
