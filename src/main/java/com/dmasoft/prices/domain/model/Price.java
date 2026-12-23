package com.dmasoft.prices.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.Currency;
import java.util.Optional;

public record Price(
        long brandId,
        long productId,
        int priceList,
        int priority,
        LocalDateTime startDate,
        LocalDateTime endDate,
        BigDecimal amount,
        Currency currency) {

    /**
     * The highest priority wins. The specification does not define what happens on equal priorities, so the most
     * recent price (and then the highest price list) is chosen to keep the result deterministic.
     */
    private static final Comparator<Price> BY_PRECEDENCE = Comparator.comparingInt(Price::priority)
            .thenComparing(Price::startDate)
            .thenComparingInt(Price::priceList);

    public static Optional<Price> selectApplicable(Collection<Price> overlappingPrices) {
        return overlappingPrices.stream().max(BY_PRECEDENCE);
    }
}
