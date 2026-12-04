package com.ferrecotiza.customer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class CustomerDtos {

    private CustomerDtos() {
    }

    public record CustomerRequest(
            @NotBlank(message = "Ingresa el nombre del cliente")
            @Size(max = 120, message = "El nombre no puede superar los 120 caracteres")
            String name,

            @NotBlank(message = "Ingresa el teléfono")
            @Pattern(regexp = "^\\+?[0-9 -]{7,20}$", message = "El teléfono no es válido (solo números, 7 a 15 dígitos)")
            String phone) {
    }

    public record CustomerResponse(Long id, String name, String phone) {
        static CustomerResponse from(Customer c) {
            return new CustomerResponse(c.getId(), c.getName(), c.getPhone());
        }
    }
}
