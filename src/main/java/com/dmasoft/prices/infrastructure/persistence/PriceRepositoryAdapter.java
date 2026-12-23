package com.dmasoft.prices.infrastructure.persistence;

import com.dmasoft.prices.domain.model.Price;
import com.dmasoft.prices.domain.model.PriceQuery;
import com.dmasoft.prices.domain.port.out.PriceRepository;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class PriceRepositoryAdapter implements PriceRepository {

    private final PriceJpaRepository jpaRepository;

    PriceRepositoryAdapter(PriceJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<Price> findInForce(PriceQuery query) {
        return jpaRepository.findInForce(query.applicationDate(), query.productId(), query.brandId()).stream()
                .map(PriceEntity::toDomain)
                .toList();
    }
}
