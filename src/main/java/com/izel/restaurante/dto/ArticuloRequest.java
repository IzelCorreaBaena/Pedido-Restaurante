package com.izel.restaurante.dto;

import com.izel.restaurante.model.Categoria;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ArticuloRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 80, message = "Máximo 80 caracteres")
        String nombre,

        @Size(max = 255, message = "Máximo 255 caracteres")
        String descripcion,

        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio debe ser mayor que 0")
        @Digits(integer = 6, fraction = 2, message = "Máximo 2 decimales")
        BigDecimal precio,

        @NotNull(message = "La categoría es obligatoria")
        Categoria categoria) {
}
