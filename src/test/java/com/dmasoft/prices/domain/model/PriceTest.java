package com.dmasoft.prices.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Currency;
import java.util.List;
import org.junit.jupiter.api.Test;

class PriceTest {

    private static final LocalDateTime JUNE_14 = LocalDateTime.of(2020, 6, 14, 0, 0);

    @Test
    void selectsTheHighestPriorityWhenPricesOverlap() {
        Price base = price(1, 0, JUNE_14);
        Price promotion = price(2, 1, JUNE_14);

        assertThat(Price.selectApplicable(List.of(base, promotion))).contains(promotion);
        assertThat(Price.selectApplicable(List.of(promotion, base))).contains(promotion);
    }

    @Test
    void priorityPrevailsOverAMoreRecentStartDate() {
        Price promotion = price(1, 1, JUNE_14);
        Price recent = price(2, 0, JUNE_14.plusDays(1));

        assertThat(Price.selectApplicable(List.of(promotion, recent))).contains(promotion);
    }

    @Test
    void selectsTheMostRecentStartDateOnEqualPriority() {
        Price older = price(2, 1, JUNE_14);
        Price recent = price(1, 1, JUNE_14.plusDays(1));

        assertThat(Price.selectApplicable(List.of(recent, older))).contains(recent);
    }

    @Test
    void selectsTheHighestPriceListOnEqualPriorityAndStartDate() {
        Price first = price(1, 1, JUNE_14);
        Price second = price(2, 1, JUNE_14);

        assertThat(Price.selectApplicable(List.of(second, first))).contains(second);
    }

    @Test
    void selectsNothingWhenThereAreNoPrices() {
        assertThat(Price.selectApplicable(List.of())).isEmpty();
    }

    private static Price price(int priceList, int priority, LocalDateTime startDate) {
        return new Price(1, 35455, priceList, priority, startDate, startDate.plusMonths(1),
                new BigDecimal("35.50"), Currency.getInstance("EUR"));
    }
}
