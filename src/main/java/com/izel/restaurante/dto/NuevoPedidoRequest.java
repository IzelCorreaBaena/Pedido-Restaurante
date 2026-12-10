package com.izel.restaurante.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

/** El cliente solo envía ids y cantidades: los precios los pone el servidor. */
public record NuevoPedidoRequest(
        @Size(max = 60, message = "Máximo 60 caracteres")
        String nombreCliente,

        @Min(value = 1, message = "Mesa no válida")
        int mesa,

        @NotEmpty(message = "El pedido debe tener al menos un artículo")
        @Size(max = 50, message = "Demasiadas líneas en un pedido")
        List<@Valid Linea> lineas) {

    public record Linea(
            @NotNull(message = "Falta el artículo") Long articuloId,
            @Min(value = 1, message = "Cantidad mínima 1") @Max(value = 50, message = "Cantidad máxima 50") int cantidad) {
    }
}
