package com.dmasoft.prices.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.dmasoft.prices.domain.model.Price;
import com.dmasoft.prices.domain.model.PriceQuery;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Currency;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(PriceRepositoryAdapter.class)
class PriceRepositoryAdapterTest {

    @Autowired
    private PriceRepositoryAdapter adapter;

    @Test
    void mapsEveryColumnToTheDomain() {
        assertThat(adapter.findInForce(query("2020-06-14T10:00:00", 35455, 1))).containsExactly(new Price(
                1, 35455, 1, 0,
                LocalDateTime.parse("2020-06-14T00:00:00"), LocalDateTime.parse("2020-12-31T23:59:59"),
                new BigDecimal("35.50"), Currency.getInstance("EUR")));
    }

    @Test
    void returnsAllTheOverlappingPrices() {
        assertThat(priceListsAt("2020-06-14T16:00:00")).containsExactlyInAnyOrder(1, 2);
    }

    @ParameterizedTest
    @CsvSource({
            "2020-06-14T14:59:59, false",
            "2020-06-14T15:00:00, true",
            "2020-06-14T18:30:00, true",
            "2020-06-14T18:30:01, false"
    })
    void includesBothEndsOfTheDateRange(String date, boolean inForce) {
        assertThat(priceListsAt(date).contains(2)).isEqualTo(inForce);
    }

    @ParameterizedTest
    @CsvSource({
            "2020-06-13T23:59:59, 35455, 1",
            "2020-06-14T10:00:00, 99999, 1",
            "2020-06-14T10:00:00, 35455, 2"
    })
    void returnsNothingWhenDateProductOrBrandDoNotMatch(String date, long productId, long brandId) {
        assertThat(adapter.findInForce(query(date, productId, brandId))).isEmpty();
    }

    private List<Integer> priceListsAt(String date) {
        return adapter.findInForce(query(date, 35455, 1)).stream().map(Price::priceList).toList();
    }

    private static PriceQuery query(String date, long productId, long brandId) {
        return new PriceQuery(LocalDateTime.parse(date), productId, brandId);
    }
}
