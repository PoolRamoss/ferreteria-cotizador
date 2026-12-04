package com.ferrecotiza.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record ProductRequest(
            /** Opcional: si se omite, el servidor genera uno con el prefijo de la categoría (ej. CEM-004). */
            @Size(max = 30, message = "El código no puede superar los 30 caracteres")
            @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "El código solo admite letras, números, punto, guion y guion bajo")
            String code,

            @NotBlank(message = "Ingresa el nombre")
            @Size(max = 160, message = "El nombre no puede superar los 160 caracteres")
            String name,

            @NotNull(message = "Selecciona una categoría")
            Long categoryId,

            @NotNull(message = "Selecciona la unidad")
            Unit unit,

            @NotNull(message = "Ingresa el costo")
            @DecimalMin(value = "0.00", message = "El costo no puede ser negativo")
            @Digits(integer = 10, fraction = 2, message = "El costo admite hasta 2 decimales")
            BigDecimal cost,

            @NotNull(message = "Ingresa el precio de venta")
            @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
            @Digits(integer = 10, fraction = 2, message = "El precio admite hasta 2 decimales")
            BigDecimal salePrice,

            @NotNull(message = "Ingresa el stock mínimo")
            @DecimalMin(value = "0", message = "El stock mínimo no puede ser negativo")
            @Digits(integer = 9, fraction = 3, message = "El stock mínimo admite hasta 3 decimales")
            BigDecimal minStock,

            /** Solo se usa al crear: genera un movimiento de entrada con motivo INITIAL. */
            @DecimalMin(value = "0", message = "El stock inicial no puede ser negativo")
            @Digits(integer = 9, fraction = 3, message = "El stock inicial admite hasta 3 decimales")
            BigDecimal initialStock) {
    }

    public record ProductResponse(
            Long id,
            String code,
            String name,
            Long categoryId,
            String categoryName,
            Unit unit,
            BigDecimal cost,
            BigDecimal salePrice,
            BigDecimal minStock,
            BigDecimal currentStock,
            boolean lowStock,
            boolean active) {
    }

    public record CategoryResponse(Long id, String name) {
    }
}
