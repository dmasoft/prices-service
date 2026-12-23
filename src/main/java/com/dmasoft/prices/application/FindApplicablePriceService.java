package com.dmasoft.prices.application;

import com.dmasoft.prices.domain.model.Price;
import com.dmasoft.prices.domain.model.PriceNotFoundException;
import com.dmasoft.prices.domain.model.PriceQuery;
import com.dmasoft.prices.domain.port.in.FindApplicablePriceUseCase;
import com.dmasoft.prices.domain.port.out.PriceRepository;

public class FindApplicablePriceService implements FindApplicablePriceUseCase {

    private final PriceRepository priceRepository;

    public FindApplicablePriceService(PriceRepository priceRepository) {
        this.priceRepository = priceRepository;
    }

    @Override
    public Price find(PriceQuery query) {
        return Price.selectApplicable(priceRepository.findInForce(query))
                .orElseThrow(() -> new PriceNotFoundException(query));
    }
}
