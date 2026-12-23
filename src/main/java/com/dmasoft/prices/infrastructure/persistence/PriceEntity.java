package com.dmasoft.prices.infrastructure.persistence;

import com.dmasoft.prices.domain.model.Price;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Currency;

@Entity
@Table(name = "PRICES")
class PriceEntity {

    @Id
    private Long id;

    private long brandId;

    private long productId;

    private int priceList;

    private int priority;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    @Column(name = "PRICE", precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "CURR", length = 3)
    private Currency currency;

    protected PriceEntity() {
    }

    Price toDomain() {
        return new Price(brandId, productId, priceList, priority, startDate, endDate, amount, currency);
    }
}
