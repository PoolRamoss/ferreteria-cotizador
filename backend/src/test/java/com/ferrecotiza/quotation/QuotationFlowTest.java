package com.ferrecotiza.quotation;

import com.ferrecotiza.AbstractIntegrationTest;
import com.ferrecotiza.common.ConflictException;
import com.ferrecotiza.quotation.QuotationDtos.ItemRequest;
import com.ferrecotiza.quotation.QuotationDtos.QuotationRequest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class QuotationFlowTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired QuotationService quotationService;

    private long customerId() throws Exception {
        String json = mvc.perform(post("/api/customers").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cliente Prueba\",\"phone\":\"999111222\"}"))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private long product(String price, String initialStock) throws Exception {
        String code = "Q-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String json = mvc.perform(post("/api/products").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"%s","name":"Producto %s","categoryId":1,"unit":"UNIT","cost":"1.00",
                                 "salePrice":"%s","minStock":"0","initialStock":"%s"}
                                """.formatted(code, code, price, initialStock)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private String body(long customer, String... items) {
        return "{\"customerId\":%d,\"notes\":\"Entrega en obra\",\"items\":[%s]}"
                .formatted(customer, String.join(",", items));
    }

    private String item(long product, String qty, String discount) {
        return "{\"productId\":%d,\"quantity\":\"%s\"%s}".formatted(product, qty,
                discount == null ? "" : ",\"discountPct\":\"" + discount + "\"");
    }

    private long createQuote(long customer, String... items) throws Exception {
        String json = mvc.perform(post("/api/quotations").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body(customer, items)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private ResultActions act(String action, long id) throws Exception {
        return mvc.perform(post("/api/quotations/" + id + "/" + action).header("Authorization", bearer()));
    }

    private ResultActions stockOf(long productId) throws Exception {
        return mvc.perform(get("/api/products/" + productId).header("Authorization", bearer()));
    }

    @Test
    void createComputesTotalsOnTheServerWithIgv() throws Exception {
        long customer = customerId();
        long cement = product("32.90", "100");
        long nails = product("6.50", "100");

        mvc.perform(post("/api/quotations").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(customer, item(cement, "10", "10"), item(nails, "2.5", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.number").value(org.hamcrest.Matchers.matchesPattern("COT-\\d{4,}")))
                .andExpect(jsonPath("$.items[0].unitPrice").value(32.90))
                .andExpect(jsonPath("$.items[0].lineTotal").value(296.10))   // 329.00 - 10 %
                .andExpect(jsonPath("$.items[1].lineTotal").value(16.25))
                .andExpect(jsonPath("$.subtotal").value(312.35))
                .andExpect(jsonPath("$.igv").value(56.22))                    // 312.35 * 0.18 = 56.223
                .andExpect(jsonPath("$.total").value(368.57))
                .andExpect(jsonPath("$.validUntil").exists());
    }

    @Test
    void numbersAreSequential() throws Exception {
        long customer = customerId();
        long p = product("10.00", "10");
        int a = Integer.parseInt(JsonPath.<String>read(mvc.perform(post("/api/quotations")
                .header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
                .content(body(customer, item(p, "1", null)))).andReturn().getResponse().getContentAsString(),
                "$.number").substring(4));
        int b = Integer.parseInt(JsonPath.<String>read(mvc.perform(post("/api/quotations")
                .header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
                .content(body(customer, item(p, "1", null)))).andReturn().getResponse().getContentAsString(),
                "$.number").substring(4));
        assertThat(b).isEqualTo(a + 1);
    }

    @Test
    void validationErrors() throws Exception {
        long customer = customerId();
        long p = product("10.00", "10");
        mvc.perform(post("/api/quotations").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists())
                .andExpect(jsonPath("$.errors.items").value("Agrega al menos un producto"));
        mvc.perform(post("/api/quotations").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(customer, item(p, "1", "101"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['items[0].discountPct']").value("El descuento no puede superar el 100 %"));
        mvc.perform(post("/api/quotations").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(customer, item(p, "1", null), item(p, "2", null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.items").value("Hay productos repetidos en la cotización"));
        mvc.perform(post("/api/quotations").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(customer, item(999999, "1", null))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyDraftsCanBeEditedOrDeleted() throws Exception {
        long customer = customerId();
        long p = product("10.00", "10");
        long id = createQuote(customer, item(p, "1", null));

        mvc.perform(put("/api/quotations/" + id).header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body(customer, item(p, "3", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(35.40));   // 30.00 + 18 %

        act("send", id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SENT"));
        act("send", id).andExpect(status().isOk());   // reenviar es idempotente
        mvc.perform(put("/api/quotations/" + id).header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body(customer, item(p, "5", null))))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/quotations/" + id).header("Authorization", bearer()))
                .andExpect(status().isConflict());

        long draft = createQuote(customer, item(p, "1", null));
        mvc.perform(delete("/api/quotations/" + draft).header("Authorization", bearer()))
                .andExpect(status().isNoContent());
    }

    @Test
    void acceptingDeductsStockAndRecordsMovements() throws Exception {
        long customer = customerId();
        long cement = product("30.00", "50");
        long nails = product("5.00", "8");
        long id = createQuote(customer, item(cement, "20", null), item(nails, "2.5", "10"));

        act("send", id).andExpect(status().isOk());
        act("accept", id).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.acceptedAt").exists());

        stockOf(cement).andExpect(jsonPath("$.currentStock").value(30));
        stockOf(nails).andExpect(jsonPath("$.currentStock").value(5.5));
        mvc.perform(get("/api/stock/movements").param("productId", String.valueOf(cement))
                        .param("type", "OUT").header("Authorization", bearer()))
                .andExpect(jsonPath("$.content[0].reason").value("QUOTATION_ACCEPTED"))
                .andExpect(jsonPath("$.content[0].referenceType").value("QUOTATION"))
                .andExpect(jsonPath("$.content[0].referenceId").value((int) id));
    }

    @Test
    void acceptingWithMissingStockChangesNothing() throws Exception {
        long customer = customerId();
        long plenty = product("30.00", "50");
        long scarce = product("5.00", "3");
        long id = createQuote(customer, item(plenty, "10", null), item(scarce, "4", null));

        act("accept", id).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("disponible 3, solicitado 4")));

        stockOf(plenty).andExpect(jsonPath("$.currentStock").value(50));   // atómico: nada se descontó
        stockOf(scarce).andExpect(jsonPath("$.currentStock").value(3));
        mvc.perform(get("/api/quotations/" + id).header("Authorization", bearer()))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void finalStatesCannotChange() throws Exception {
        long customer = customerId();
        long p = product("10.00", "100");
        long accepted = createQuote(customer, item(p, "1", null));
        act("accept", accepted).andExpect(status().isOk());
        act("accept", accepted).andExpect(status().isConflict());     // no descuenta dos veces
        act("reject", accepted).andExpect(status().isConflict());
        act("send", accepted).andExpect(status().isConflict());
        stockOf(p).andExpect(jsonPath("$.currentStock").value(99));

        long rejected = createQuote(customer, item(p, "1", null));
        act("reject", rejected).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
        act("accept", rejected).andExpect(status().isConflict());
        stockOf(p).andExpect(jsonPath("$.currentStock").value(99));
    }

    @Test
    void listFiltersByStatusAndText() throws Exception {
        long customer = customerId();
        long p = product("10.00", "100");
        long id = createQuote(customer, item(p, "1", null));
        act("reject", id).andExpect(status().isOk());

        mvc.perform(get("/api/quotations").param("status", "REJECTED").param("size", "100")
                        .header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id==" + id + ")].status").value("REJECTED"));
        mvc.perform(get("/api/quotations").param("q", "cliente prueba").param("status", "DRAFT")
                        .header("Authorization", bearer()))
                .andExpect(status().isOk());
    }

    @Test
    void concurrentAcceptsOfTheSameQuoteDeductStockOnce() throws Exception {
        long customer = customerId();
        long p = product("10.00", "10");
        long id = createQuote(customer, item(p, "6", null));
        int succeeded = runConcurrently(4, () -> quotationService.accept(id, TEST_EMAIL));
        assertThat(succeeded).isEqualTo(1);
        stockOf(p).andExpect(jsonPath("$.currentStock").value(4));
    }

    @Test
    void competingQuotesCannotOversellTheSameStock() throws Exception {
        long customer = customerId();
        long p = product("10.00", "10");
        List<Long> quotes = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            quotes.add(createQuote(customer, item(p, "4", null)));
        }
        java.util.concurrent.atomic.AtomicInteger next = new java.util.concurrent.atomic.AtomicInteger();
        int succeeded = runConcurrently(3, () -> quotationService.accept(quotes.get(next.getAndIncrement()), TEST_EMAIL));
        assertThat(succeeded).isEqualTo(2);   // 10 unidades, 3 cotizaciones de 4: solo caben 2
        stockOf(p).andExpect(jsonPath("$.currentStock").value(2));
    }

    private int runConcurrently(int threads, java.util.concurrent.Callable<Object> action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        action.call();
                        return true;
                    } catch (ConflictException e) {
                        return false;
                    }
                }));
            }
            start.countDown();
            int ok = 0;
            for (Future<Boolean> f : results) {
                if (f.get()) ok++;
            }
            return ok;
        } finally {
            pool.shutdownNow();
        }
    }
}
