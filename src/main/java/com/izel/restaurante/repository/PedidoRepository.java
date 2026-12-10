package com.izel.restaurante.repository;

import com.izel.restaurante.model.EstadoPedido;
import com.izel.restaurante.model.Pedido;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    /** Carga mesa y líneas en la misma consulta para evitar el problema N+1. */
    @EntityGraph(attributePaths = {"mesa", "lineas", "lineas.articulo"})
    List<Pedido> findByEstadoInOrderByFechaCreacionAsc(Collection<EstadoPedido> estados);

    @EntityGraph(attributePaths = {"mesa", "lineas", "lineas.articulo"})
    List<Pedido> findByEstadoAndFechaPagoBetweenOrderByFechaPagoDesc(
            EstadoPedido estado, LocalDateTime desde, LocalDateTime hasta);

    @EntityGraph(attributePaths = {"mesa", "lineas", "lineas.articulo"})
    Optional<Pedido> findFirstByMesaNumeroAndNombreClienteIgnoreCaseAndEstadoInOrderByFechaCreacionDesc(
            int numeroMesa, String nombreCliente, Collection<EstadoPedido> estados);

    @EntityGraph(attributePaths = {"mesa", "lineas", "lineas.articulo"})
    Optional<Pedido> findWithLineasById(Long id);

    List<Pedido> findByEstado(EstadoPedido estado);
}
