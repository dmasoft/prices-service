package com.dmasoft.prices.infrastructure.rest;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class PriceApiE2ETest {

    private static final String PATH = "/v1/prices/applicable";

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest(name = "Test {index}: {0} -> price list {1}, {2} EUR")
    @CsvSource({
            "2020-06-14T10:00:00, 1, 35.50, 2020-06-14T00:00:00, 2020-12-31T23:59:59",
            "2020-06-14T16:00:00, 2, 25.45, 2020-06-14T15:00:00, 2020-06-14T18:30:00",
            "2020-06-14T21:00:00, 1, 35.50, 2020-06-14T00:00:00, 2020-12-31T23:59:59",
            "2020-06-15T10:00:00, 3, 30.50, 2020-06-15T00:00:00, 2020-06-15T11:00:00",
            "2020-06-16T21:00:00, 4, 38.95, 2020-06-15T16:00:00, 2020-12-31T23:59:59"
    })
    void returnsTheApplicablePrice(
            String date, int priceList, String price, String startDate, String endDate) throws Exception {
        request(date, "35455", "1")
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.productId").value(35455))
                .andExpect(jsonPath("$.brandId").value(1))
                .andExpect(jsonPath("$.priceList").value(priceList))
                .andExpect(jsonPath("$.startDate").value(startDate))
                .andExpect(jsonPath("$.endDate").value(endDate))
                .andExpect(jsonPath("$.currency").value("EUR"))
                // Raw text: JsonPath would read a double and hide a lost decimal (35.5 instead of 35.50)
                .andExpect(content().string(containsString("\"price\":" + price)));
    }

    @ParameterizedTest
    @CsvSource({
            "2019-01-01T00:00:00, 35455, 1",
            "2020-06-14T10:00:00, 99999, 1",
            "2020-06-14T10:00:00, 35455, 2"
    })
    void returns404WhenNoPriceApplies(String date, String productId, String brandId) throws Exception {
        request(date, productId, brandId)
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value(containsString("product " + productId)))
                .andExpect(jsonPath("$.instance").value(PATH));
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
    void returns400WhenAParameterIsInvalid(
            String date, String productId, String brandId, String invalidParameter) throws Exception {
        expectBadRequest(request(date, productId, brandId), invalidParameter);
    }

    @Test
    void returns400WhenAParameterIsMissing() throws Exception {
        expectBadRequest(
                mockMvc.perform(get(PATH).param("applicationDate", "2020-06-14T10:00:00").param("productId", "35455")),
                "brandId");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/openapi.yaml", "/swagger-ui/index.html"})
    void publishesTheContractAndSwaggerUi(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }

    @Test
    void reportsValidationErrorsInEnglishWhateverTheClientLanguage() throws Exception {
        mockMvc.perform(get(PATH)
                        .locale(Locale.forLanguageTag("es"))
                        .param("applicationDate", "2020-06-14T10:00:00")
                        .param("productId", "0")
                        .param("brandId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("productId: must be greater than or equal to 1"));
    }

    @Test
    void swaggerUiLoadsTheContract() throws Exception {
        mockMvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/openapi.yaml"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/v3/api-docs", "/v3/api-docs.yaml"})
    void doesNotPublishAGeneratedContract(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isNotFound());
    }

    private ResultActions request(String date, String productId, String brandId) throws Exception {
        return mockMvc.perform(get(PATH)
                .param("applicationDate", date)
                .param("productId", productId)
                .param("brandId", brandId));
    }

    private static void expectBadRequest(ResultActions response, String invalidParameter) throws Exception {
        response.andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value(containsString(invalidParameter)))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }
}
