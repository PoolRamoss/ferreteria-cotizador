package com.ferrecotiza.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Ingresa tu correo") @Email(message = "El correo no es válido") String email,
            @NotBlank(message = "Ingresa tu contraseña") String password) {
    }

    public record UserResponse(Long id, String email, String name) {
        static UserResponse from(AppUser user) {
            return new UserResponse(user.getId(), user.getEmail(), user.getName());
        }
    }

    public record LoginResponse(String token, Instant expiresAt, UserResponse user) {
    }
}
