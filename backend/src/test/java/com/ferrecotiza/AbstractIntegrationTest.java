package com.ferrecotiza;

import com.ferrecotiza.auth.AppUser;
import com.ferrecotiza.auth.AppUserRepository;
import com.ferrecotiza.auth.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/** Base de las pruebas de integración: un PostgreSQL real compartido por todas las clases. */
@SpringBootTest(properties = "app.jwt.secret=test-secret-test-secret-test-secret-123456")
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    protected static final String TEST_EMAIL = "tester@demo.com";
    protected static final String TEST_PASSWORD = "clave-segura-1";

    @Autowired protected AppUserRepository users;
    @Autowired protected PasswordEncoder encoder;
    @Autowired protected JwtService jwtService;

    @BeforeEach
    void ensureTestUser() {
        if (users.findByEmailIgnoreCase(TEST_EMAIL).isEmpty()) {
            users.save(new AppUser(TEST_EMAIL, encoder.encode(TEST_PASSWORD), "Tester"));
        }
    }

    protected String bearer() {
        AppUser user = users.findByEmailIgnoreCase(TEST_EMAIL).orElseThrow();
        return "Bearer " + jwtService.issue(user).value();
    }
}
