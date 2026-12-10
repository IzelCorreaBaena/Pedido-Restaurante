package com.izel.restaurante.dto;

import com.izel.restaurante.model.Articulo;
import com.izel.restaurante.model.Categoria;
import java.math.BigDecimal;

public record ArticuloResponse(Long id, String nombre, String descripcion, BigDecimal precio, Categoria categoria) {

    public static ArticuloResponse de(Articulo a) {
        return new ArticuloResponse(a.getId(), a.getNombre(), a.getDescripcion(), a.getPrecio(), a.getCategoria());
    }
}
