package com.izel.restaurante.model;

import jakarta.persistence.*;

@Entity
@Table(name = "mesas")
public class Mesa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private int numero;

    /** Las mesas no se borran (tienen pedidos asociados): se desactivan. */
    @Column(nullable = false)
    private boolean activa = true;

    protected Mesa() {
    }

    public Mesa(int numero) {
        this.numero = numero;
    }

    public Long getId() { return id; }
    public int getNumero() { return numero; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
}
