package com.izel.restaurante.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Introduce el usuario") String username,
        @NotBlank(message = "Introduce la contraseña") String password) {
}
