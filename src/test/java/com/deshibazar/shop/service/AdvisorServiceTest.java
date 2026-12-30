package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.Views.AdviceView;
import com.deshibazar.shop.dto.Views.ProductCard;
import com.deshibazar.shop.service.ProductService.Candidate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdvisorServiceTest {

    private final ProductService products = mock(ProductService.class);
    private final AiAdvisor ai = mock(AiAdvisor.class);
    private final AdvisorService advisor = new AdvisorService(products, ai);

    private static Candidate wallet(long id, boolean inStock, double rating, long reviews) {
        return new Candidate(new ProductCard(id, "Wallet " + id, "", BigDecimal.TEN, null, BigDecimal.TEN, false, inStock,
                rating, reviews, "Wallets", "Bifold", BigDecimal.ONE, "Leather"), 0);
    }

    @BeforeEach
    void setUp() {
        when(products.candidates(any(), anyInt())).thenReturn(List.of(wallet(1, true, 5, 1), wallet(2, true, 4.8, 40),
                wallet(3, false, 5, 90), wallet(4, true, 2, 10)));
        when(ai.choose(any(), any(), any())).thenReturn(Optional.empty());
    }

    @Test
    void manyGoodReviewsWinAndSoldOutProductsAreLeftOut() {
        AdviceView advice = advisor.advise("wallets", "me");
        assertThat(advice.ai()).isFalse();
        assertThat(advice.best().id()).isEqualTo(2);
        assertThat(advice.reason()).contains("4.8 of 5 by 40 customers");
        assertThat(advice.others()).extracting(ProductCard::id).containsExactly(1L, 4L);
    }

    @Test
    void usesTheAnswerOfTheAiButNeverAnUnknownProduct() {
        when(ai.choose(any(), any(), any())).thenReturn(Optional.of(new AiAdvisor.Choice(4, List.of(4L, 99L, 1L), "Because")));
        AdviceView advice = advisor.advise("wallet", "me");
        assertThat(advice.ai()).isTrue();
        assertThat(advice.best().id()).isEqualTo(4);
        assertThat(advice.others()).extracting(ProductCard::id).containsExactly(1L);
        when(ai.choose(any(), any(), any())).thenReturn(Optional.of(new AiAdvisor.Choice(99, List.of(), "Because")));
        assertThat(advisor.advise("wallet", "me").ai()).isFalse();
    }
}
