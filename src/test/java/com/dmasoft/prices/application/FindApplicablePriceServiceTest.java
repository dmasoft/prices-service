package com.dmasoft.prices.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dmasoft.prices.domain.model.Price;
import com.dmasoft.prices.domain.model.PriceNotFoundException;
import com.dmasoft.prices.domain.model.PriceQuery;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Currency;
import java.util.List;
import org.junit.jupiter.api.Test;

class FindApplicablePriceServiceTest {

    private static final PriceQuery QUERY = new PriceQuery(LocalDateTime.of(2020, 6, 14, 16, 0), 35455, 1);

    @Test
    void returnsTheHighestPriorityPriceInForceForTheQuery() {
        Price base = price(1, 0, "35.50");
        Price promotion = price(2, 1, "25.45");
        var service = new FindApplicablePriceService(
                query -> query.equals(QUERY) ? List.of(promotion, base) : List.of());

        assertThat(service.find(QUERY)).isEqualTo(promotion);
    }

    @Test
    void failsWhenNoPriceIsInForce() {
        var service = new FindApplicablePriceService(query -> List.of());

        assertThatThrownBy(() -> service.find(QUERY))
                .isInstanceOf(PriceNotFoundException.class)
                .hasMessage("No applicable price for product 35455 and brand 1 at 2020-06-14T16:00");
    }

    private static Price price(int priceList, int priority, String amount) {
        return new Price(1, 35455, priceList, priority, QUERY.applicationDate().minusHours(1),
                QUERY.applicationDate().plusHours(1), new BigDecimal(amount), Currency.getInstance("EUR"));
    }
}
