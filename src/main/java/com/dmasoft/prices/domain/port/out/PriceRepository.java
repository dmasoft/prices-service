package com.dmasoft.prices.domain.port.out;

import com.dmasoft.prices.domain.model.Price;
import com.dmasoft.prices.domain.model.PriceQuery;
import java.util.List;

public interface PriceRepository {

    /**
     * Returns every price in force for the query, whatever its priority.
     */
    List<Price> findInForce(PriceQuery query);
}
