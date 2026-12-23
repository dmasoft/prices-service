package com.dmasoft.prices.infrastructure.rest;

import com.dmasoft.prices.domain.model.Price;
import com.dmasoft.prices.domain.model.PriceQuery;
import com.dmasoft.prices.domain.port.in.FindApplicablePriceUseCase;
import com.dmasoft.prices.infrastructure.rest.api.ApplicablePrice;
import com.dmasoft.prices.infrastructure.rest.api.PricesApi;
import java.time.LocalDateTime;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PriceController implements PricesApi {

    private final FindApplicablePriceUseCase findApplicablePrice;

    PriceController(FindApplicablePriceUseCase findApplicablePrice) {
        this.findApplicablePrice = findApplicablePrice;
    }

    @Override
    public ApplicablePrice getApplicablePrice(LocalDateTime applicationDate, Long productId, Long brandId) {
        return toResponse(findApplicablePrice.find(new PriceQuery(applicationDate, productId, brandId)));
    }

    private static ApplicablePrice toResponse(Price price) {
        return new ApplicablePrice()
                .productId(price.productId())
                .brandId(price.brandId())
                .priceList(price.priceList())
                .startDate(price.startDate())
                .endDate(price.endDate())
                .price(price.amount())
                .currency(price.currency().getCurrencyCode());
    }
}
