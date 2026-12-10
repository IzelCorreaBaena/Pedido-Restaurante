package com.izel.restaurante.exception;

/** Regla de negocio incumplida (p. ej. cobrar un pedido sin cuenta pedida). Se traduce a HTTP 409. */
public class OperacionNoValidaException extends RuntimeException {
    public OperacionNoValidaException(String mensaje) {
        super(mensaje);
    }
}
