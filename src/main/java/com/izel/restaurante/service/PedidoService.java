package com.izel.restaurante.service;

import com.izel.restaurante.dto.NuevoPedidoRequest;
import com.izel.restaurante.dto.PedidoResponse;
import com.izel.restaurante.dto.ResumenDiarioResponse;
import com.izel.restaurante.exception.RecursoNoEncontradoException;
import com.izel.restaurante.model.*;
import com.izel.restaurante.repository.ArticuloRepository;
import com.izel.restaurante.repository.MesaRepository;
import com.izel.restaurante.repository.PedidoRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PedidoService {

    /** Pedidos que aparecen en el panel de cocina. */
    static final Set<EstadoPedido> ACTIVOS = EnumSet.of(
            EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO_PARA_ENTREGAR,
            EstadoPedido.ENTREGADO, EstadoPedido.CUENTA_PEDIDA);

    /** Pedidos a los que el mismo cliente puede seguir añadiendo platos. */
    static final Set<EstadoPedido> ABIERTOS = EnumSet.of(
            EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO_PARA_ENTREGAR, EstadoPedido.ENTREGADO);

    private final PedidoRepository pedidos;
    private final MesaRepository mesas;
    private final ArticuloRepository articulos;
    private final Clock clock;

    public PedidoService(PedidoRepository pedidos, MesaRepository mesas, ArticuloRepository articulos, Clock clock) {
        this.pedidos = pedidos;
        this.mesas = mesas;
        this.articulos = articulos;
        this.clock = clock;
    }

    /**
     * Crea un pedido o, si el mismo cliente ya tiene uno abierto en esa mesa,
     * le añade los artículos (así puede pedir postre después del principal).
     */
    @Transactional
    public PedidoResponse crearOAmpliar(NuevoPedidoRequest req) {
        Mesa mesa = mesas.findByNumeroAndActivaTrue(req.mesa())
                .orElseThrow(() -> new RecursoNoEncontradoException("La mesa " + req.mesa() + " no existe"));
        String nombre = (req.nombreCliente() == null || req.nombreCliente().isBlank())
                ? "Mesa " + mesa.getNumero()
                : req.nombreCliente().trim();

        Pedido pedido = pedidos
                .findFirstByMesaNumeroAndNombreClienteIgnoreCaseAndEstadoInOrderByFechaCreacionDesc(
                        mesa.getNumero(), nombre, ABIERTOS)
                .orElseGet(() -> new Pedido(mesa, nombre));

        for (NuevoPedidoRequest.Linea linea : req.lineas()) {
            Articulo articulo = articulos.findByIdAndActivoTrue(linea.articuloId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "El artículo " + linea.articuloId() + " no está en la carta"));
            pedido.agregarArticulo(articulo, linea.cantidad());
        }
        return PedidoResponse.de(pedidos.save(pedido));
    }

    public List<PedidoResponse> listarActivos() {
        return pedidos.findByEstadoInOrderByFechaCreacionAsc(ACTIVOS).stream().map(PedidoResponse::de).toList();
    }

    @Transactional
    public PedidoResponse avanzar(Long id) {
        Pedido pedido = buscar(id);
        pedido.avanzarEnCocina();
        return PedidoResponse.de(pedido);
    }

    @Transactional
    public PedidoResponse solicitarCuenta(Long id, MetodoPago metodo) {
        Pedido pedido = buscar(id);
        pedido.solicitarCuenta(metodo);
        return PedidoResponse.de(pedido);
    }

    @Transactional
    public PedidoResponse marcarPagado(Long id) {
        Pedido pedido = buscar(id);
        pedido.marcarPagado();
        return PedidoResponse.de(pedido);
    }

    @Transactional
    public PedidoResponse forzarEstado(Long id, EstadoPedido estado) {
        Pedido pedido = buscar(id);
        pedido.forzarEstado(estado);
        return PedidoResponse.de(pedido);
    }

    @Transactional
    public void eliminar(Long id) {
        pedidos.delete(buscar(id));
    }

    public ResumenDiarioResponse resumenDeHoy() {
        LocalDate hoy = LocalDate.now(clock);
        List<PedidoResponse> pagadosHoy = pedidos
                .findByEstadoAndFechaPagoBetweenOrderByFechaPagoDesc(
                        EstadoPedido.PAGADO, hoy.atStartOfDay(), hoy.plusDays(1).atStartOfDay())
                .stream().map(PedidoResponse::de).toList();

        BigDecimal ventas = pagadosHoy.stream().map(PedidoResponse::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        long tarjeta = pagadosHoy.stream().filter(p -> p.metodoPago() == MetodoPago.TARJETA).count();
        long efectivo = pagadosHoy.stream().filter(p -> p.metodoPago() == MetodoPago.EFECTIVO).count();
        return new ResumenDiarioResponse(ventas, pagadosHoy.size(), tarjeta, efectivo, pagadosHoy);
    }

    @Transactional
    public void limpiarHistorial() {
        pedidos.deleteAll(pedidos.findByEstado(EstadoPedido.PAGADO));
    }

    private Pedido buscar(Long id) {
        return pedidos.findWithLineasById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pedido " + id));
    }
}
