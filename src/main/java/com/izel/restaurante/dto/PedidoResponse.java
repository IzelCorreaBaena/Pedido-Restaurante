package com.izel.restaurante.dto;

import com.izel.restaurante.model.EstadoPedido;
import com.izel.restaurante.model.LineaPedido;
import com.izel.restaurante.model.MetodoPago;
import com.izel.restaurante.model.Pedido;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PedidoResponse(
        Long id,
        int mesa,
        String nombreCliente,
        EstadoPedido estado,
        MetodoPago metodoPago,
        List<LineaResponse> lineas,
        BigDecimal subtotal,
        BigDecimal igic,
        BigDecimal total,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaPago) {

    public record LineaResponse(Long articuloId, String nombre, int cantidad, BigDecimal precioUnitario, BigDecimal importe) {
        static LineaResponse de(LineaPedido l) {
            return new LineaResponse(l.getArticulo().getId(), l.getArticulo().getNombre(),
                    l.getCantidad(), l.getPrecioUnitario(), l.getImporte());
        }
    }

    public static PedidoResponse de(Pedido p) {
        return new PedidoResponse(
                p.getId(),
                p.getMesa().getNumero(),
                p.getNombreCliente(),
                p.getEstado(),
                p.getMetodoPago(),
                p.getLineas().stream().map(LineaResponse::de).toList(),
                p.getSubtotal(),
                p.getIgic(),
                p.getTotal(),
                p.getFechaCreacion(),
                p.getFechaPago());
    }
}
