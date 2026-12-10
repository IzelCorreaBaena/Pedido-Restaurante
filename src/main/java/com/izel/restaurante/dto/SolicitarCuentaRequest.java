package com.izel.restaurante.dto;

import com.izel.restaurante.model.MetodoPago;
import jakarta.validation.constraints.NotNull;

public record SolicitarCuentaRequest(@NotNull(message = "Indica el método de pago") MetodoPago metodoPago) {
}
