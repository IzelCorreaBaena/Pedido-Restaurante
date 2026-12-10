package com.izel.restaurante.controller;

import static com.izel.restaurante.config.OpenApiConfig.BEARER;

import com.izel.restaurante.dto.*;
import com.izel.restaurante.service.CartaService;
import com.izel.restaurante.service.MesaService;
import com.izel.restaurante.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Administración")
@SecurityRequirement(name = BEARER)
public class AdminController {

    private final CartaService cartaService;
    private final MesaService mesaService;
    private final PedidoService pedidoService;

    public AdminController(CartaService cartaService, MesaService mesaService, PedidoService pedidoService) {
        this.cartaService = cartaService;
        this.mesaService = mesaService;
        this.pedidoService = pedidoService;
    }

    // ---------- Carta ----------

    @PostMapping("/articulos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Añadir artículo a la carta")
    public ArticuloResponse crearArticulo(@Valid @RequestBody ArticuloRequest req) {
        return cartaService.crear(req);
    }

    @PutMapping("/articulos/{id}")
    @Operation(summary = "Editar artículo")
    public ArticuloResponse editarArticulo(@PathVariable Long id, @Valid @RequestBody ArticuloRequest req) {
        return cartaService.actualizar(id, req);
    }

    @DeleteMapping("/articulos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Quitar artículo de la carta")
    public void eliminarArticulo(@PathVariable Long id) {
        cartaService.eliminar(id);
    }

    // ---------- Mesas ----------

    @PutMapping("/mesas")
    @Operation(summary = "Configurar el número de mesas")
    public MesasResponse configurarMesas(@Valid @RequestBody ConfigMesasRequest req) {
        return mesaService.configurar(req.numMesas());
    }

    // ---------- Pedidos ----------

    @PutMapping("/pedidos/{id}/estado")
    @Operation(summary = "Cambiar el estado de un pedido manualmente")
    public PedidoResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambiarEstadoRequest req) {
        return pedidoService.forzarEstado(id, req.estado());
    }

    // ---------- Historial ----------

    @GetMapping("/historial/hoy")
    @Operation(summary = "Ventas y pedidos cobrados hoy")
    public ResumenDiarioResponse resumenDeHoy() {
        return pedidoService.resumenDeHoy();
    }

    @DeleteMapping("/historial")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Borrar el historial de pedidos cobrados")
    public void limpiarHistorial() {
        pedidoService.limpiarHistorial();
    }
}
