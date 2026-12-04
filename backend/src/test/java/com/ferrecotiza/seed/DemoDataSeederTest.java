package com.ferrecotiza.seed;

import com.ferrecotiza.auth.AuthService;
import com.ferrecotiza.dashboard.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** Arranca con la base vacía (contenedor propio) y APP_SEED_DEMO=true, como lo haría docker compose. */
@Testcontainers
@SpringBootTest(properties = {
        "app.jwt.secret=test-secret-test-secret-test-secret-123456",
        "app.seed.demo=true"})
class DemoDataSeederTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired JdbcTemplate jdbc;
    @Autowired AuthService auth;
    @Autowired DashboardService dashboard;
    @Autowired DemoDataSeeder seeder;

    private long count(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }

    @Test
    void seedsCatalogAndQuotationsInAllStates() {
        assertThat(count("select count(*) from products")).isBetween(40L, 50L);
        assertThat(count("select count(*) from customers")).isEqualTo(6);
        assertThat(count("select count(*) from quotations")).isEqualTo(8);

        Map<String, Long> byStatus = new java.util.HashMap<>();
        jdbc.query("select status, count(*) c from quotations group by status",
                rs -> { byStatus.put(rs.getString("status"), rs.getLong("c")); });
        assertThat(byStatus).containsEntry("DRAFT", 2L).containsEntry("SENT", 2L)
                .containsEntry("ACCEPTED", 3L).containsEntry("REJECTED", 1L);

        assertThat(count("select count(distinct category_id) from products")).isEqualTo(8);
        assertThat(count("select count(*) from quotations where number !~ '^COT-[0-9]{4}$'")).isZero();
    }

    @Test
    void stockIsConsistentAndNeverNegative() {
        assertThat(count("select count(*) from product_stock where current_stock < 0")).isZero();
        // las cotizaciones aceptadas dejaron un movimiento de salida por línea
        assertThat(count("select count(*) from stock_movements where reason = 'QUOTATION_ACCEPTED'"))
                .isEqualTo(count("""
                        select count(*) from quotation_items i join quotations q on q.id = i.quotation_id
                        where q.status = 'ACCEPTED'"""));
    }

    @Test
    void demoUserCanLogInAndPanelShowsData() {
        assertThat(auth.login("admin@demo.com", "demo1234").token()).isNotBlank();
        var panel = dashboard.build();
        assertThat(panel.salesThisMonth().total()).isGreaterThan(BigDecimal.ZERO);
        assertThat(panel.salesThisMonth().quotationCount()).isEqualTo(3);
        assertThat(panel.lowStock().count()).isBetween(4L, 10L);
        assertThat(panel.pendingQuotations().count()).isEqualTo(4);
        assertThat(panel.topQuoted()).hasSize(5);
    }

    @Test
    void runningTwiceDoesNotDuplicateData() {
        long before = count("select count(*) from products");
        seeder.run(mock(ApplicationArguments.class));
        assertThat(count("select count(*) from products")).isEqualTo(before);
        assertThat(count("select count(*) from users")).isEqualTo(1);
    }
}
