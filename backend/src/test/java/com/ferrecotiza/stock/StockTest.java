package com.ferrecotiza.stock;

import com.ferrecotiza.AbstractIntegrationTest;
import com.ferrecotiza.common.ConflictException;
import com.ferrecotiza.stock.StockDtos.MovementRequest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StockTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired StockService stockService;

    private long createProduct(String minStock, String initialStock) throws Exception {
        return createProduct("KG", minStock, initialStock);
    }

    private long createProduct(String unit, String minStock, String initialStock) throws Exception {
        String code = "S-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String initial = initialStock == null ? "" : ",\"initialStock\":\"" + initialStock + "\"";
        String json = mvc.perform(post("/api/products").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"%s","name":"Producto %s","categoryId":1,"unit":"%s","cost":"10.00",
                                 "salePrice":"15.00","minStock":"%s"%s}
                                """.formatted(code, code, unit, minStock, initial)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private ResultActions movement(long productId, String type, String qty, String reason, String occurredAt)
            throws Exception {
        String when = occurredAt == null ? "" : ",\"occurredAt\":\"" + occurredAt + "\"";
        return mvc.perform(post("/api/stock/movements").header("Authorization", bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"productId":%d,"type":"%s","quantity":"%s","reason":"%s","note":"prueba"%s}
                        """.formatted(productId, type, qty, reason, when)));
    }

    private ResultActions product(long id) throws Exception {
        return mvc.perform(get("/api/products/" + id).header("Authorization", bearer()));
    }

    @Test
    void stockIsCalculatedFromMovements() throws Exception {
        long id = createProduct("5", null);
        product(id).andExpect(jsonPath("$.currentStock").value(0));

        movement(id, "IN", "50", "PURCHASE", null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdBy").value("Tester"));
        movement(id, "OUT", "12.5", "DIRECT_SALE", null).andExpect(status().isCreated());

        product(id).andExpect(jsonPath("$.currentStock").value(37.5))
                .andExpect(jsonPath("$.lowStock").value(false));
    }

    @Test
    void initialStockCreatesAnInitialMovement() throws Exception {
        long id = createProduct("5", "40");
        product(id).andExpect(jsonPath("$.currentStock").value(40));

        mvc.perform(get("/api/stock/movements").param("productId", String.valueOf(id))
                        .header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].reason").value("INITIAL"))
                .andExpect(jsonPath("$.content[0].type").value("IN"));
    }

    @Test
    void outgoingBeyondAvailableStockIsRejectedAndNothingChanges() throws Exception {
        long id = createProduct("0", "10");
        movement(id, "OUT", "10.001", "DAMAGE", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.quantity").exists());
        product(id).andExpect(jsonPath("$.currentStock").value(10));
        movement(id, "OUT", "10", "DAMAGE", null).andExpect(status().isCreated());
        product(id).andExpect(jsonPath("$.currentStock").value(0));
    }

    @Test
    void reasonMustMatchMovementType() throws Exception {
        long id = createProduct("0", "10");
        movement(id, "IN", "1", "DAMAGE", null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reason").exists());
        movement(id, "OUT", "1", "INITIAL", null).andExpect(status().isBadRequest());
        movement(id, "OUT", "1", "QUOTATION_ACCEPTED", null).andExpect(status().isBadRequest());
    }

    @Test
    void invalidQuantityAndFutureDateAreRejected() throws Exception {
        long id = createProduct("0", "10");
        movement(id, "IN", "0", "PURCHASE", null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.quantity").value("La cantidad debe ser mayor a 0"));
        String future = Instant.now().plus(2, ChronoUnit.DAYS).toString();
        movement(id, "IN", "1", "PURCHASE", future).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.occurredAt").value("La fecha no puede estar en el futuro"));
        movement(999999, "IN", "1", "PURCHASE", null).andExpect(status().isNotFound());
    }

    @Test
    void onlyMeasuredUnitsAcceptFractionalQuantities() throws Exception {
        long whole = createProduct("UNIT", "0", "10");
        movement(whole, "IN", "1.5", "PURCHASE", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.quantity").value(org.hamcrest.Matchers.containsString("enteras")));
        movement(whole, "IN", "2.0", "PURCHASE", null).andExpect(status().isCreated());

        String code = "K-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String json = mvc.perform(post("/api/products").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"%s","name":"Clavos %s","categoryId":1,"unit":"KG","cost":"4.00",
                                 "salePrice":"6.00","minStock":"0","initialStock":"2.5"}
                                """.formatted(code, code)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long kg = ((Number) JsonPath.read(json, "$.id")).longValue();
        movement(kg, "OUT", "0.75", "DIRECT_SALE", null).andExpect(status().isCreated());

        mvc.perform(post("/api/products").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Cerradura %s","categoryId":1,"unit":"UNIT","cost":"4.00",
                                 "salePrice":"6.00","minStock":"0","initialStock":"2.5"}
                                """.formatted(code)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.initialStock").exists());
    }

    @Test
    void lowStockAlertFollowsStockLevel() throws Exception {
        long id = createProduct("5", "3");
        mvc.perform(get("/api/stock/low").header("Authorization", bearer()))
                .andExpect(jsonPath("$[*].id", hasItem((int) id)));

        movement(id, "IN", "10", "PURCHASE", null).andExpect(status().isCreated());
        mvc.perform(get("/api/stock/low").header("Authorization", bearer()))
                .andExpect(jsonPath("$[*].id", not(hasItem((int) id))));
    }

    @Test
    void historyFiltersByTypeAndDateRange() throws Exception {
        long id = createProduct("0", "20");
        movement(id, "OUT", "2", "DIRECT_SALE", "2026-03-10T15:00:00Z").andExpect(status().isCreated());
        movement(id, "OUT", "3", "DIRECT_SALE", "2026-03-20T15:00:00Z").andExpect(status().isCreated());

        mvc.perform(get("/api/stock/movements").param("productId", String.valueOf(id))
                        .param("type", "OUT").param("from", "2026-03-15").param("to", "2026-03-31")
                        .header("Authorization", bearer()))
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].quantity").value(3));
    }

    @Test
    void concurrentWithdrawalsCannotMakeStockNegative() throws Exception {
        long id = createProduct("0", "10");
        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        MovementRequest request = new MovementRequest(id, MovementType.OUT, new BigDecimal("4"),
                MovementReason.DIRECT_SALE, null, null);
        try {
            java.util.List<Future<Boolean>> results = new java.util.ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<Boolean> task = () -> {
                    start.await();
                    try {
                        stockService.register(request, TEST_EMAIL);
                        return true;
                    } catch (ConflictException e) {
                        return false;
                    }
                };
                results.add(pool.submit(task));
            }
            start.countDown();
            long succeeded = 0;
            for (Future<Boolean> f : results) {
                if (f.get()) succeeded++;
            }
            // 10 unidades, salidas de 4: solo caben 2
            assertThat(succeeded).isEqualTo(2);
        } finally {
            pool.shutdownNow();
        }
        product(id).andExpect(jsonPath("$.currentStock").value(2));
    }
}
