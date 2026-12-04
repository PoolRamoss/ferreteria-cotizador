package com.ferrecotiza.stock;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class StockDtos {

    private StockDtos() {
    }

    public record MovementRequest(
            @NotNull(message = "Selecciona un producto")
            Long productId,

            @NotNull(message = "Selecciona el tipo de movimiento")
            MovementType type,

            @NotNull(message = "Ingresa la cantidad")
            @DecimalMin(value = "0.001", message = "La cantidad debe ser mayor a 0")
            @Digits(integer = 9, fraction = 3, message = "La cantidad admite hasta 3 decimales")
            BigDecimal quantity,

            @NotNull(message = "Selecciona el motivo")
            MovementReason reason,

            @Size(max = 255, message = "La nota no puede superar los 255 caracteres")
            String note,

            /** Fecha y hora del movimiento. Si se omite, se usa el momento actual. */
            Instant occurredAt) {
    }

    public record MovementResponse(
            Long id,
            Long productId,
            String productCode,
            String productName,
            String unit,
            MovementType type,
            BigDecimal quantity,
            MovementReason reason,
            String note,
            String referenceType,
            Long referenceId,
            Instant occurredAt,
            String createdBy) {
    }
}
