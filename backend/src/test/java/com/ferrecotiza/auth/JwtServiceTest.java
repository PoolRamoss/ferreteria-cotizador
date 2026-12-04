package com.ferrecotiza.auth;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234";
    private final AppUser user = new AppUser("ana@demo.com", "hash", "Ana");

    private JwtService service(Clock clock) {
        return new JwtService(new JwtProperties(SECRET, 8), clock);
    }

    @Test
    void validTokenReturnsSubject() {
        JwtService service = service(Clock.systemUTC());
        String token = service.issue(user).value();
        assertThat(service.validate(token)).contains("ana@demo.com");
    }

    @Test
    void expiredTokenIsRejected() {
        Instant start = Instant.parse("2026-01-01T10:00:00Z");
        String token = service(Clock.fixed(start, ZoneOffset.UTC)).issue(user).value();
        Clock nineHoursLater = Clock.fixed(start.plus(Duration.ofHours(9)), ZoneOffset.UTC);
        assertThat(service(nineHoursLater).validate(token)).isEmpty();
    }

    @Test
    void tamperedOrForeignTokenIsRejected() {
        JwtService service = service(Clock.systemUTC());
        String token = service.issue(user).value();
        JwtService other = new JwtService(new JwtProperties("another-secret-another-secret-123456", 8), Clock.systemUTC());
        assertThat(other.validate(token)).isEmpty();
        assertThat(service.validate(token + "x")).isEmpty();
        assertThat(service.validate("no-es-un-token")).isEmpty();
    }

    @Test
    void shortSecretFailsFast() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("corta", 8), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
    }
}
