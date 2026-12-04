package com.ferrecotiza.quotation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class QuotationDtos {

    private QuotationDtos() {
    }

    public record QuotationRequest(
            @NotNull(message = "Selecciona un cliente")
            Long customerId,

            @Size(max = 500, message = "Las notas no pueden superar los 500 caracteres")
            String notes,

            @NotEmpty(message = "Agrega al menos un producto")
            @Size(max = 100, message = "Una cotización admite hasta 100 productos")
            @Valid
            List<ItemRequest> items) {
    }

    /** El precio no se envía: el servidor usa el precio vigente del producto. */
    public record ItemRequest(
            @NotNull(message = "Selecciona un producto")
            Long productId,

            @NotNull(message = "Ingresa la cantidad")
            @DecimalMin(value = "0.001", message = "La cantidad debe ser mayor a 0")
            @Digits(integer = 9, fraction = 3, message = "La cantidad admite hasta 3 decimales")
            BigDecimal quantity,

            @DecimalMin(value = "0", message = "El descuento no puede ser negativo")
            @DecimalMax(value = "100", message = "El descuento no puede superar el 100 %")
            @Digits(integer = 3, fraction = 2, message = "El descuento admite hasta 2 decimales")
            BigDecimal discountPct) {
    }

    public record QuotationSummary(
            Long id,
            String number,
            QuotationStatus status,
            Long customerId,
            String customerName,
            String customerPhone,
            LocalDate issuedAt,
            LocalDate validUntil,
            boolean expired,
            BigDecimal total) {
    }

    public record ItemResponse(
            Long id,
            Long productId,
            String productName,
            String unit,
            BigDecimal unitPrice,
            BigDecimal quantity,
            BigDecimal discountPct,
            BigDecimal lineTotal) {
    }

    public record QuotationDetail(
            Long id,
            String number,
            QuotationStatus status,
            Long customerId,
            String customerName,
            String customerPhone,
            LocalDate issuedAt,
            LocalDate validUntil,
            boolean expired,
            String notes,
            List<ItemResponse> items,
            BigDecimal subtotal,
            BigDecimal igvRate,
            BigDecimal igv,
            BigDecimal total,
            Instant acceptedAt) {
    }
}
