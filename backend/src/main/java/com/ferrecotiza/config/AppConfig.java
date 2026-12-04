package com.ferrecotiza.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class AppConfig {

    public static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Lima");

    /** Reloj inyectable para poder fijar la fecha en las pruebas. */
    @Bean
    public Clock clock() {
        return Clock.system(BUSINESS_ZONE);
    }
}
