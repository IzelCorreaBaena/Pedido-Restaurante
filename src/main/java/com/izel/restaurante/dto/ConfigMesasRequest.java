package com.izel.restaurante.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record ConfigMesasRequest(
        @Min(value = 1, message = "Mínimo 1 mesa") @Max(value = 50, message = "Máximo 50 mesas") int numMesas) {
}
