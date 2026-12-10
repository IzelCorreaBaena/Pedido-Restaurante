package com.izel.restaurante.model;

import com.izel.restaurante.exception.OperacionNoValidaException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "pedidos")
public class Pedido {

    /** IGIC general de Canarias. */
    public static final BigDecimal TIPO_IGIC = new BigDecimal("0.07");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mesa_id")
    private Mesa mesa;

    @Column(nullable = false, length = 60)
    private String nombreCliente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoPedido estado = EstadoPedido.EN_PREPARACION;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private MetodoPago metodoPago;

    @Column(nullable = false)
    private LocalDateTime fechaCreacion;

    private LocalDateTime fechaPago;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<LineaPedido> lineas = new ArrayList<>();

    protected Pedido() {
    }

    public Pedido(Mesa mesa, String nombreCliente) {
        this.mesa = Objects.requireNonNull(mesa);
        this.nombreCliente = Objects.requireNonNull(nombreCliente);
        this.fechaCreacion = LocalDateTime.now();
    }

    // ---------- Reglas de negocio ----------

    /** Añade un artículo; si ya estaba en el pedido, suma la cantidad. */
    public void agregarArticulo(Articulo articulo, int cantidad) {
        if (!estado.admiteNuevosArticulos()) {
            throw new OperacionNoValidaException("El pedido #" + id + " ya está cerrado y no admite más artículos");
        }
        if (cantidad <= 0) {
            throw new OperacionNoValidaException("La cantidad debe ser mayor que 0");
        }
        for (LineaPedido linea : lineas) {
            boolean mismoArticulo = linea.getArticulo().equals(articulo)
                    || (linea.getArticulo().getId() != null && linea.getArticulo().getId().equals(articulo.getId()));
            if (mismoArticulo && linea.getPrecioUnitario().compareTo(articulo.getPrecio()) == 0) {
                linea.sumarCantidad(cantidad);
                return;
            }
        }
        lineas.add(new LineaPedido(this, articulo, cantidad));
    }

    /** Cocina: EN_PREPARACION → LISTO_PARA_ENTREGAR → ENTREGADO. */
    public void avanzarEnCocina() {
        EstadoPedido siguiente = estado.siguienteEnCocina();
        if (siguiente == null) {
            throw new OperacionNoValidaException("El pedido en estado " + estado + " no se puede avanzar desde cocina");
        }
        estado = siguiente;
    }

    /** El cliente pide la cuenta indicando cómo va a pagar. */
    public void solicitarCuenta(MetodoPago metodo) {
        if (estado == EstadoPedido.CUENTA_PEDIDA || estado == EstadoPedido.PAGADO) {
            throw new OperacionNoValidaException("La cuenta de este pedido ya se ha solicitado");
        }
        this.metodoPago = Objects.requireNonNull(metodo);
        this.estado = EstadoPedido.CUENTA_PEDIDA;
    }

    /** El personal confirma el cobro. */
    public void marcarPagado() {
        if (estado != EstadoPedido.CUENTA_PEDIDA) {
            throw new OperacionNoValidaException("Solo se puede cobrar un pedido con la cuenta pedida");
        }
        this.estado = EstadoPedido.PAGADO;
        this.fechaPago = LocalDateTime.now();
    }

    /** Cambio manual de estado (solo administración, para corregir errores). */
    public void forzarEstado(EstadoPedido nuevo) {
        this.estado = Objects.requireNonNull(nuevo);
        this.fechaPago = nuevo == EstadoPedido.PAGADO ? LocalDateTime.now() : null;
    }

    // ---------- Importes ----------

    public BigDecimal getSubtotal() {
        return lineas.stream()
                .map(LineaPedido::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getIgic() {
        return getSubtotal().multiply(TIPO_IGIC).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getTotal() {
        return getSubtotal().add(getIgic());
    }

    // ---------- Getters ----------

    public Long getId() { return id; }
    public Mesa getMesa() { return mesa; }
    public String getNombreCliente() { return nombreCliente; }
    public EstadoPedido getEstado() { return estado; }
    public MetodoPago getMetodoPago() { return metodoPago; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public LocalDateTime getFechaPago() { return fechaPago; }
    public List<LineaPedido> getLineas() { return Collections.unmodifiableList(lineas); }
}
