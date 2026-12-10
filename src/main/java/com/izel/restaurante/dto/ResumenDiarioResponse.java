package com.izel.restaurante.dto;

import java.math.BigDecimal;
import java.util.List;

public record ResumenDiarioResponse(
        BigDecimal totalVentas,
        int totalPedidos,
        long pagosTarjeta,
        long pagosEfectivo,
        List<PedidoResponse> pedidos) {
}
