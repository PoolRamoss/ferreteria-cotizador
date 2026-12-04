package com.ferrecotiza.pdf;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Datos del negocio (ficticios) que se imprimen en el encabezado de la cotización. */
@ConfigurationProperties("app.business")
public record BusinessProperties(String name, String tagline, String ruc, String address, String phone) {
}
