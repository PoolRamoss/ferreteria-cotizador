package com.ferrecotiza.product;

import com.ferrecotiza.AbstractIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductControllerTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;

    private String body(String code, String name, long categoryId, String price, String minStock) {
        return """
                {"code":"%s","name":"%s","categoryId":%d,"unit":"BAG","cost":"30.00","salePrice":"%s","minStock":"%s"}
                """.formatted(code, name, categoryId, price, minStock);
    }

    private String uniqueCode() {
        return "T-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private long firstCategoryId() throws Exception {
        String json = mvc.perform(get("/api/categories").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$[0].id")).longValue();
    }

    private ResultActions create(String json) throws Exception {
        return mvc.perform(post("/api/products").header("Authorization", bearer())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void createReadUpdateAndDeactivate() throws Exception {
        long category = firstCategoryId();
        String code = uniqueCode();

        String created = create(body(code.toLowerCase(), "Cemento Portland tipo I 42.5 kg", category, "32.50", "10"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.currentStock").value(0))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");

        mvc.perform(put("/api/products/" + id).header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(code, "Cemento Portland tipo I 42.5 kg (nuevo)", category, "33.00", "10")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salePrice").value(33.00));

        mvc.perform(delete("/api/products/" + id).header("Authorization", bearer()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/products/" + id).header("Authorization", bearer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateCodeIsConflict() throws Exception {
        long category = firstCategoryId();
        String code = uniqueCode();
        create(body(code, "Clavo 2 pulgadas", category, "5.00", "1")).andExpect(status().isCreated());
        create(body(code, "Otro producto", category, "5.00", "1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.code").value("Ya existe un producto con el código " + code));
    }

    @Test
    void invalidPayloadReturnsFieldErrors() throws Exception {
        create("{\"code\":\"mal código!\",\"name\":\"\",\"unit\":\"UNIT\",\"cost\":\"-1\",\"salePrice\":\"10.123\",\"minStock\":\"0\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.code").value("El código solo admite letras, números, punto, guion y guion bajo"))
                .andExpect(jsonPath("$.errors.name").value("Ingresa el nombre"))
                .andExpect(jsonPath("$.errors.categoryId").value("Selecciona una categoría"))
                .andExpect(jsonPath("$.errors.cost").value("El costo no puede ser negativo"))
                .andExpect(jsonPath("$.errors.salePrice").value("El precio admite hasta 2 decimales"));
    }

    @Test
    void searchFiltersByTextAndLowStock() throws Exception {
        long category = firstCategoryId();
        String code = uniqueCode();
        create(body(code, "Brocha especial zzqx", category, "9.90", "5")).andExpect(status().isCreated());

        mvc.perform(get("/api/products").param("q", "zzqx").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].code").value(code))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        mvc.perform(get("/api/products").param("q", code.toLowerCase()).header("Authorization", bearer()))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        // stock actual 0 <= mínimo 5 -> aparece como stock bajo
        mvc.perform(get("/api/products").param("lowStock", "true").param("size", "100")
                        .header("Authorization", bearer()))
                .andExpect(jsonPath("$.content[*].code", hasItem(code)));

        mvc.perform(get("/api/products").param("q", "zzqx").param("categoryId", "999999")
                        .header("Authorization", bearer()))
                .andExpect(jsonPath("$.content[*].code", not(hasItem(code))));
    }

    @Test
    void unknownSortFieldIsBadRequest() throws Exception {
        mvc.perform(get("/api/products").param("sort", "noExiste,asc").header("Authorization", bearer()))
                .andExpect(status().isBadRequest());
    }

    private String bodyWithoutCode(String name, long categoryId) {
        return """
                {"name":"%s","categoryId":%d,"unit":"UNIT","cost":"10.00","salePrice":"15.00","minStock":"1"}
                """.formatted(name, categoryId);
    }

    @Test
    void codeIsGeneratedFromTheCategoryPrefixWhenOmitted() throws Exception {
        long category = firstCategoryId();   // "Cemento y agregados" -> prefijo CEM
        String first = create(bodyWithoutCode("Producto auto 1", category)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(org.hamcrest.Matchers.matchesPattern("CEM-\\d{3,}")))
                .andReturn().getResponse().getContentAsString();
        String second = create(bodyWithoutCode("Producto auto 2", category)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        int a = Integer.parseInt(JsonPath.<String>read(first, "$.code").substring(4));
        int b = Integer.parseInt(JsonPath.<String>read(second, "$.code").substring(4));
        org.assertj.core.api.Assertions.assertThat(b).isEqualTo(a + 1);
    }

    @Test
    void generatedCodesNeverCollideUnderConcurrentCreation() throws Exception {
        long category = firstCategoryId();
        int threads = 6;
        var pool = java.util.concurrent.Executors.newFixedThreadPool(threads);
        var start = new java.util.concurrent.CountDownLatch(1);
        var results = new java.util.ArrayList<java.util.concurrent.Future<String>>();
        try {
            for (int i = 0; i < threads; i++) {
                int n = i;
                results.add(pool.submit(() -> {
                    start.await();
                    return create(bodyWithoutCode("Concurrente " + n, category)).andReturn().getResponse().getContentAsString();
                }));
            }
            start.countDown();
            var codes = new java.util.HashSet<String>();
            for (var f : results) {
                codes.add(JsonPath.read(f.get(), "$.code"));
            }
            org.assertj.core.api.Assertions.assertThat(codes).hasSize(threads);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void explicitCodeStillWinsAndUpdateKeepsTheCodeWhenOmitted() throws Exception {
        long category = firstCategoryId();
        String code = uniqueCode();
        String created = create(body(code, "Con código propio", category, "5.00", "1"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.code").value(code))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");
        mvc.perform(put("/api/products/" + id).header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(bodyWithoutCode("Renombrado", category)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.name").value("Renombrado"));
    }

    @Test
    void everySupportedUnitCanBeUsedAndUnknownOnesAreRejected() throws Exception {
        long category = firstCategoryId();
        for (Unit unit : Unit.values()) {
            create("""
                    {"name":"Producto en %s","categoryId":%d,"unit":"%s","cost":"1.00","salePrice":"2.00","minStock":"0"}
                    """.formatted(unit, category, unit))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.unit").value(unit.name()));
        }
        create("""
                {"name":"Unidad inventada","categoryId":%d,"unit":"PARSEC","cost":"1.00","salePrice":"2.00","minStock":"0"}
                """.formatted(category)).andExpect(status().isBadRequest());
    }
}
