package com.dmasoft.prices.infrastructure.rest;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.dmasoft.prices.domain.port.in.FindApplicablePriceUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class UnexpectedErrorE2ETest {

    @LocalServerPort
    private int port;

    @MockitoBean
    private FindApplicablePriceUseCase findApplicablePrice;

    @Test
    void returns500WithoutInternalDetails() {
        when(findApplicablePrice.find(any())).thenThrow(new IllegalStateException("internal detail"));

        // trace and message: Spring Boot adds those fields on request when it is configured as "on-param"
        String body = given().port(port)
                .queryParam("applicationDate", "2020-06-14T10:00:00")
                .queryParam("productId", "35455")
                .queryParam("brandId", "1")
                .queryParam("trace", "true")
                .queryParam("message", "true")
                .get("/v1/prices/applicable").then()
                .statusCode(500)
                .extract().asString();

        assertThat(body)
                .contains("\"status\":500")
                .doesNotContain("\"trace\"", "IllegalStateException", "internal detail", "com.dmasoft");
    }
}
