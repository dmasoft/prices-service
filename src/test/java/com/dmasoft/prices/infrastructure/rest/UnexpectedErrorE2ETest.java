package com.dmasoft.prices.infrastructure.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.dmasoft.prices.domain.port.in.FindApplicablePriceUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Needs a real server: MockMvc rethrows unhandled exceptions instead of rendering the error response.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class UnexpectedErrorE2ETest {

    @Autowired
    private TestRestTemplate restTemplate;

    @MockitoBean
    private FindApplicablePriceUseCase findApplicablePrice;

    @Test
    void returns500WithoutInternalDetails() {
        when(findApplicablePrice.find(any())).thenThrow(new IllegalStateException("internal detail"));

        // trace and message: Spring Boot adds those fields on request when it is configured as "on-param"
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/v1/prices/applicable?applicationDate=2020-06-14T10:00:00&productId=35455&brandId=1"
                        + "&trace=true&message=true",
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody())
                .contains("\"status\":500")
                .doesNotContain("\"trace\"", "IllegalStateException", "internal detail", "com.dmasoft");
    }
}
