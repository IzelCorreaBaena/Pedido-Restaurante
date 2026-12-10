package com.izel.restaurante.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.izel.restaurante.exception.OperacionNoValidaException;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests unitarios de las reglas de negocio del pedido (sin Spring ni base de datos). */
class PedidoTest {

    private Pedido pedido;
    private Articulo papas;
    private Articulo pizza;

    @BeforeEach
    void setUp() {
        pedido = new Pedido(new Mesa(1), "Ana");
        papas = new Articulo("Papas arrugadas", "", new BigDecimal("4.50"), Categoria.ENTRANTES);
        pizza = new Articulo("Pizza", "", new BigDecimal("9.00"), Categoria.PRINCIPALES);
    }

    @Test
    @DisplayName("Un pedido nuevo empieza en preparación")
    void estadoInicial() {
        assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.EN_PREPARACION);
        assertThat(pedido.getTotal()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Calcula subtotal, IGIC al 7% y total redondeando a céntimos")
    void calculaImportesConIgic() {
        pedido.agregarArticulo(papas, 2);  // 9.00
        pedido.agregarArticulo(pizza, 1);  // 9.00

        assertThat(pedido.getSubtotal()).isEqualByComparingTo("18.00");
        assertThat(pedido.getIgic()).isEqualByComparingTo("1.26");
        assertThat(pedido.getTotal()).isEqualByComparingTo("19.26");
    }

    @Test
    @DisplayName("El IGIC se redondea al céntimo más cercano")
    void redondeoIgic() {
        pedido.agregarArticulo(new Articulo("Café", "", new BigDecimal("1.30"), Categoria.BEBIDAS), 1);
        // 1.30 * 0.07 = 0.091 → 0.09
        assertThat(pedido.getIgic()).isEqualByComparingTo("0.09");
        assertThat(pedido.getTotal()).isEqualByComparingTo("1.39");
    }

    @Test
    @DisplayName("Añadir el mismo artículo suma la cantidad en la misma línea")
    void agrupaArticulosRepetidos() {
        pedido.agregarArticulo(papas, 1);
        pedido.agregarArticulo(papas, 2);

        assertThat(pedido.getLineas()).hasSize(1);
        assertThat(pedido.getLineas().getFirst().getCantidad()).isEqualTo(3);
    }

    @Test
    @DisplayName("Cambiar el precio de la carta no altera pedidos ya hechos")
    void guardaPrecioDelMomento() {
        pedido.agregarArticulo(papas, 1);
        papas.actualizar("Papas arrugadas", "", new BigDecimal("6.00"), Categoria.ENTRANTES);

        assertThat(pedido.getSubtotal()).isEqualByComparingTo("4.50");
    }

    @Test
    @DisplayName("Cocina avanza: preparación → listo → entregado, y no más allá")
    void avanceEnCocina() {
        pedido.avanzarEnCocina();
        assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.LISTO_PARA_ENTREGAR);
        pedido.avanzarEnCocina();
        assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.ENTREGADO);

        assertThatThrownBy(pedido::avanzarEnCocina).isInstanceOf(OperacionNoValidaException.class);
    }

    @Test
    @DisplayName("Flujo de pago: pedir cuenta y cobrar")
    void flujoDePago() {
        pedido.agregarArticulo(pizza, 1);
        pedido.solicitarCuenta(MetodoPago.TARJETA);

        assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.CUENTA_PEDIDA);
        assertThat(pedido.getMetodoPago()).isEqualTo(MetodoPago.TARJETA);

        pedido.marcarPagado();
        assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PAGADO);
        assertThat(pedido.getFechaPago()).isNotNull();
    }

    @Test
    @DisplayName("No se puede cobrar un pedido sin haber pedido la cuenta")
    void noSeCobraSinCuenta() {
        assertThatThrownBy(pedido::marcarPagado)
                .isInstanceOf(OperacionNoValidaException.class)
                .hasMessageContaining("cuenta pedida");
    }

    @Test
    @DisplayName("No se puede pedir la cuenta dos veces")
    void cuentaDuplicada() {
        pedido.solicitarCuenta(MetodoPago.EFECTIVO);
        assertThatThrownBy(() -> pedido.solicitarCuenta(MetodoPago.TARJETA))
                .isInstanceOf(OperacionNoValidaException.class);
    }

    @Test
    @DisplayName("Un pedido con la cuenta pedida no admite más artículos")
    void cerradoNoAdmiteArticulos() {
        pedido.solicitarCuenta(MetodoPago.EFECTIVO);
        assertThatThrownBy(() -> pedido.agregarArticulo(papas, 1))
                .isInstanceOf(OperacionNoValidaException.class);
    }

    @Test
    @DisplayName("La cantidad debe ser positiva")
    void cantidadPositiva() {
        assertThatThrownBy(() -> pedido.agregarArticulo(papas, 0))
                .isInstanceOf(OperacionNoValidaException.class);
    }
}
