package com.ferrecotiza.dashboard;

import com.ferrecotiza.AbstractIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DashboardTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;

    private String json(String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", bearer())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private long create(String url, String body) throws Exception {
        String res = mvc.perform(post(url).header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(res, "$.id")).longValue();
    }

    private long product(String minStock, String initial) throws Exception {
        String code = "D-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return create("/api/products", """
                {"code":"%s","name":"Producto %s","categoryId":1,"unit":"UNIT","cost":"1.00","salePrice":"100.00",
                 "minStock":"%s","initialStock":"%s"}
                """.formatted(code, code, minStock, initial));
    }

    private long quote(long customer, long product, String qty) throws Exception {
        return create("/api/quotations", "{\"customerId\":%d,\"items\":[{\"productId\":%d,\"quantity\":\"%s\"}]}"
                .formatted(customer, product, qty));
    }

    @Test
    void dashboardReflectsSalesPendingLowStockAndTopProducts() throws Exception {
        long customer = create("/api/customers", "{\"name\":\"Cliente Panel\",\"phone\":\"955000111\"}");
        long hot = product("0", "500");
        long lowProduct = product("50", "10");

        String before = json("/api/dashboard");
        double salesBefore = JsonPath.<Number>read(before, "$.salesThisMonth.total").doubleValue();
        int pendingBefore = JsonPath.read(before, "$.pendingQuotations.count");

        // 6 cotizaciones del mismo producto -> debe liderar el top 5; una se acepta (2 x 100 + 18 % = 236)
        long accepted = quote(customer, hot, "2");
        for (int i = 0; i < 5; i++) {
            quote(customer, hot, "1");
        }
        mvc.perform(post("/api/quotations/" + accepted + "/accept").header("Authorization", bearer()))
                .andExpect(status().isOk());

        String after = json("/api/dashboard");
        assertThat(JsonPath.<Number>read(after, "$.salesThisMonth.total").doubleValue()).isEqualTo(salesBefore + 236.00);
        assertThat((int) JsonPath.read(after, "$.pendingQuotations.count")).isEqualTo(pendingBefore + 5);
        assertThat((int) JsonPath.read(after, "$.pendingQuotations.latest.length()")).isLessThanOrEqualTo(5);
        assertThat((int) JsonPath.read(after, "$.topQuoted.length()")).isLessThanOrEqualTo(5);
        assertThat((int) JsonPath.read(after, "$.topQuoted[0].productId")).isEqualTo((int) hot);
        assertThat((int) JsonPath.read(after, "$.topQuoted[0].quotationCount")).isEqualTo(6);
        assertThat((int) JsonPath.read(after, "$.lowStock.count")).isGreaterThanOrEqualTo(1);

        mvc.perform(get("/api/dashboard").header("Authorization", bearer()))
                .andExpect(jsonPath("$.lowStock.items[*].id", hasItem((int) lowProduct)));
    }

    @Test
    void pdfEndpointReturnsADownloadablePdf() throws Exception {
        long customer = create("/api/customers", "{\"name\":\"Cliente PDF\",\"phone\":\"955000222\"}");
        long id = quote(customer, product("0", "50"), "3");
        byte[] pdf = mvc.perform(get("/api/quotations/" + id + "/pdf").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".pdf")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        mvc.perform(get("/api/quotations/" + id + "/pdf")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/quotations/999999/pdf").header("Authorization", bearer()))
                .andExpect(status().isNotFound());
    }
}
