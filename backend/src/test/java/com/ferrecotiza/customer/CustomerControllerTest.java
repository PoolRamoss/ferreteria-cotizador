package com.ferrecotiza.customer;

import com.ferrecotiza.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CustomerControllerTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;

    private org.springframework.test.web.servlet.ResultActions create(String name, String phone) throws Exception {
        return mvc.perform(post("/api/customers").header("Authorization", bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"%s\",\"phone\":\"%s\"}".formatted(name, phone)));
    }

    @Test
    void createNormalizesPhoneAndReusesExistingCustomer() throws Exception {
        String first = create("Constructora Zeta Demo", "987 654 321").andExpect(status().isCreated())
                .andExpect(jsonPath("$.phone").value("987654321")).andReturn().getResponse().getContentAsString();
        String second = create("constructora zeta demo", "987-654-321").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(com.jayway.jsonpath.JsonPath.<Integer>read(first, "$.id"))
                .isEqualTo(com.jayway.jsonpath.JsonPath.<Integer>read(second, "$.id"));
    }

    @Test
    void invalidDataIsRejected() throws Exception {
        create("", "abc").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Ingresa el nombre del cliente"))
                .andExpect(jsonPath("$.errors.phone").exists());
    }

    @Test
    void searchByNameOrPhone() throws Exception {
        create("Ferretera Quispe Demo", "911222333").andExpect(status().isCreated());
        mvc.perform(get("/api/customers").param("q", "quispe").header("Authorization", bearer()))
                .andExpect(jsonPath("$[*].name", hasItem("Ferretera Quispe Demo")));
        mvc.perform(get("/api/customers").param("q", "911222").header("Authorization", bearer()))
                .andExpect(jsonPath("$[*].phone", hasItem("911222333")));
    }
}
