package com.dmasoft.prices.infrastructure.rest;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;

import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class PriceApiE2ETest {

    private static final String PATH = "/v1/prices/applicable";

    @LocalServerPort
    private int port;

    @ParameterizedTest(name = "Test {index}: {0} -> price list {1}, {2} EUR")
    @CsvSource({
            "2020-06-14T10:00:00, 1, 35.50, 2020-06-14T00:00:00, 2020-12-31T23:59:59",
            "2020-06-14T16:00:00, 2, 25.45, 2020-06-14T15:00:00, 2020-06-14T18:30:00",
            "2020-06-14T21:00:00, 1, 35.50, 2020-06-14T00:00:00, 2020-12-31T23:59:59",
            "2020-06-15T10:00:00, 3, 30.50, 2020-06-15T00:00:00, 2020-06-15T11:00:00",
            "2020-06-16T21:00:00, 4, 38.95, 2020-06-15T16:00:00, 2020-12-31T23:59:59"
    })
    void returnsTheApplicablePrice(String date, int priceList, String price, String startDate, String endDate) {
        String body = requestPrice(date, "35455", "1")
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("productId", equalTo(35455))
                .body("brandId", equalTo(1))
                .body("priceList", equalTo(priceList))
                .body("startDate", equalTo(startDate))
                .body("endDate", equalTo(endDate))
                .body("currency", equalTo("EUR"))
                .extract().asString();

        // Raw text: JsonPath would read a float and hide a lost decimal (35.5 instead of 35.50)
        assertThat(body).contains("\"price\":" + price + ",");
    }

    @ParameterizedTest
    @CsvSource({
            "2019-01-01T00:00:00, 35455, 1",
            "2020-06-14T10:00:00, 99999, 1",
            "2020-06-14T10:00:00, 35455, 2"
    })
    void returns404WhenNoPriceApplies(String date, String productId, String brandId) {
        requestPrice(date, productId, brandId)
                .statusCode(404)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE)
                .body("title", equalTo("Not Found"))
                .body("status", equalTo(404))
                .body("detail", containsString("product " + productId))
                .body("instance", equalTo(PATH));
    }

    @ParameterizedTest
    @CsvSource({
            "14/06/2020 10:00,          35455, 1,   applicationDate",
            "2020-02-30T10:00:00,       35455, 1,   applicationDate",
            "2020-06-14T10:00:00+02:00, 35455, 1,   applicationDate",
            "2020-06-14T10:00:00,       0,     1,   productId",
            "2020-06-14T10:00:00,       abc,   1,   productId",
            "2020-06-14T10:00:00,       35455, -1,  brandId"
    })
    void returns400WhenAParameterIsInvalid(String date, String productId, String brandId, String invalidParameter) {
        expectBadRequest(requestPrice(date, productId, brandId), invalidParameter);
    }

    @Test
    void returns400WhenAParameterIsMissing() {
        expectBadRequest(
                request().queryParam("applicationDate", "2020-06-14T10:00:00").queryParam("productId", "35455")
                        .when().get(PATH).then(),
                "brandId");
    }

    @Test
    void reportsValidationErrorsInEnglishWhateverTheClientLanguage() {
        request().header("Accept-Language", "es")
                .queryParam("applicationDate", "2020-06-14T10:00:00")
                .queryParam("productId", "0")
                .queryParam("brandId", "1")
                .when().get(PATH).then()
                .statusCode(400)
                .body("detail", equalTo("productId: must be greater than or equal to 1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/openapi.yaml", "/swagger-ui.html"})
    void publishesTheContractAndSwaggerUi(String path) {
        request().when().get(path).then().statusCode(200);
    }

    @Test
    void swaggerUiLoadsTheContract() {
        request().when().get("/v3/api-docs/swagger-config").then()
                .statusCode(200)
                .body("url", equalTo("/openapi.yaml"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/v3/api-docs", "/v3/api-docs.yaml"})
    void doesNotPublishAGeneratedContract(String path) {
        request().when().get(path).then().statusCode(404);
    }

    private RequestSpecification request() {
        return given().port(port);
    }

    private ValidatableResponse requestPrice(String date, String productId, String brandId) {
        return request()
                .queryParam("applicationDate", date)
                .queryParam("productId", productId)
                .queryParam("brandId", brandId)
                .when().get(PATH).then();
    }

    private static void expectBadRequest(ValidatableResponse response, String invalidParameter) {
        response.statusCode(400)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE)
                .body("status", equalTo(400))
                .body("detail", containsString(invalidParameter))
                .body("$", not(hasKey("trace")));
    }
}
