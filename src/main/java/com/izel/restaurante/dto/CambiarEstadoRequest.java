package com.izel.restaurante.dto;

import com.izel.restaurante.model.EstadoPedido;
import jakarta.validation.constraints.NotNull;

public record CambiarEstadoRequest(@NotNull(message = "Indica el estado") EstadoPedido estado) {
}
