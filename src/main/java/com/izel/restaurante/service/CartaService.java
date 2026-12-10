package com.izel.restaurante.service;

import com.izel.restaurante.dto.ArticuloRequest;
import com.izel.restaurante.dto.ArticuloResponse;
import com.izel.restaurante.exception.RecursoNoEncontradoException;
import com.izel.restaurante.model.Articulo;
import com.izel.restaurante.repository.ArticuloRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CartaService {

    private final ArticuloRepository articulos;

    public CartaService(ArticuloRepository articulos) {
        this.articulos = articulos;
    }

    public List<ArticuloResponse> listarCarta() {
        // Orden de la carta: entrantes, principales, postres y bebidas (orden del enum)
        return articulos.findByActivoTrue().stream()
                .sorted(Comparator.comparing(Articulo::getCategoria).thenComparing(Articulo::getNombre))
                .map(ArticuloResponse::de)
                .toList();
    }

    @Transactional
    public ArticuloResponse crear(ArticuloRequest req) {
        Articulo nuevo = new Articulo(req.nombre().trim(), limpiar(req.descripcion()), req.precio(), req.categoria());
        return ArticuloResponse.de(articulos.save(nuevo));
    }

    @Transactional
    public ArticuloResponse actualizar(Long id, ArticuloRequest req) {
        Articulo articulo = buscar(id);
        articulo.actualizar(req.nombre().trim(), limpiar(req.descripcion()), req.precio(), req.categoria());
        return ArticuloResponse.de(articulo);
    }

    /** Borrado lógico: desaparece de la carta, pero los pedidos antiguos lo conservan. */
    @Transactional
    public void eliminar(Long id) {
        buscar(id).setActivo(false);
    }

    private Articulo buscar(Long id) {
        return articulos.findByIdAndActivoTrue(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el artículo " + id));
    }

    private static String limpiar(String texto) {
        return texto == null ? "" : texto.trim();
    }
}
