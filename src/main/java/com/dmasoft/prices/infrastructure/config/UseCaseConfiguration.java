package com.dmasoft.prices.infrastructure.config;

import com.dmasoft.prices.application.FindApplicablePriceService;
import com.dmasoft.prices.domain.port.in.FindApplicablePriceUseCase;
import com.dmasoft.prices.domain.port.out.PriceRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class UseCaseConfiguration {

    @Bean
    FindApplicablePriceUseCase findApplicablePriceUseCase(PriceRepository priceRepository) {
        return new FindApplicablePriceService(priceRepository);
    }
}
