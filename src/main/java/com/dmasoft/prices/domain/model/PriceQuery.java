package com.dmasoft.prices.domain.model;

import java.time.LocalDateTime;

public record PriceQuery(LocalDateTime applicationDate, long productId, long brandId) {
}
