package com.dmasoft.prices.domain.model;

public class PriceNotFoundException extends RuntimeException {

    public PriceNotFoundException(PriceQuery query) {
        super("No applicable price for product %d and brand %d at %s"
                .formatted(query.productId(), query.brandId(), query.applicationDate()));
    }
}
