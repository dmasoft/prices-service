package com.dmasoft.prices.domain.port.in;

import com.dmasoft.prices.domain.model.Price;
import com.dmasoft.prices.domain.model.PriceQuery;

public interface FindApplicablePriceUseCase {

    /**
     * @throws com.dmasoft.prices.domain.model.PriceNotFoundException if no price applies
     */
    Price find(PriceQuery query);
}
