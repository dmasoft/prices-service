package com.dmasoft.prices.infrastructure.persistence;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface PriceJpaRepository extends Repository<PriceEntity, Long> {

    @Query("""
            select p
            from PriceEntity p
            where p.productId = :productId
              and p.brandId = :brandId
              and p.startDate <= :applicationDate
              and p.endDate >= :applicationDate
            """)
    List<PriceEntity> findInForce(LocalDateTime applicationDate, long productId, long brandId);
}
