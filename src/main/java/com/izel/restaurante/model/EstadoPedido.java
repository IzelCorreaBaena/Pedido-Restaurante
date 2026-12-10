package com.izel.restaurante.model;

/**
 * Ciclo de vida de un pedido:
 * EN_PREPARACION → LISTO_PARA_ENTREGAR → ENTREGADO → CUENTA_PEDIDA → PAGADO
 */
public enum EstadoPedido {
    EN_PREPARACION,
    LISTO_PARA_ENTREGAR,
    ENTREGADO,
    CUENTA_PEDIDA,
    PAGADO;

    /** Estado al que pasa la cocina al pulsar "avanzar", o null si cocina ya no puede avanzarlo. */
    public EstadoPedido siguienteEnCocina() {
        return switch (this) {
            case EN_PREPARACION -> LISTO_PARA_ENTREGAR;
            case LISTO_PARA_ENTREGAR -> ENTREGADO;
            default -> null;
        };
    }

    /** Un pedido abierto todavía admite que el cliente añada más platos. */
    public boolean admiteNuevosArticulos() {
        return this == EN_PREPARACION || this == LISTO_PARA_ENTREGAR || this == ENTREGADO;
    }
}
