package com.izel.restaurante.controller;

import static com.izel.restaurante.config.OpenApiConfig.BEARER;

import com.izel.restaurante.dto.NuevoPedidoRequest;
import com.izel.restaurante.dto.PedidoResponse;
import com.izel.restaurante.dto.SolicitarCuentaRequest;
import com.izel.restaurante.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pedidos")
@Tag(name = "Pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Hacer un pedido (cliente)",
            description = "Si el mismo cliente ya tiene un pedido abierto en esa mesa, se añaden los artículos a ese pedido")
    public PedidoResponse crear(@Valid @RequestBody NuevoPedidoRequest req) {
        return pedidoService.crearOAmpliar(req);
    }

    @PostMapping("/{id}/cuenta")
    @Operation(summary = "Pedir la cuenta (cliente)")
    public PedidoResponse pedirCuenta(@PathVariable Long id, @Valid @RequestBody SolicitarCuentaRequest req) {
        return pedidoService.solicitarCuenta(id, req.metodoPago());
    }

    @GetMapping
    @SecurityRequirement(name = BEARER)
    @Operation(summary = "Pedidos activos (cocina)")
    public List<PedidoResponse> activos() {
        return pedidoService.listarActivos();
    }

    @PostMapping("/{id}/avanzar")
    @SecurityRequirement(name = BEARER)
    @Operation(summary = "Avanzar estado en cocina", description = "EN_PREPARACION → LISTO_PARA_ENTREGAR → ENTREGADO")
    public PedidoResponse avanzar(@PathVariable Long id) {
        return pedidoService.avanzar(id);
    }

    @PostMapping("/{id}/cobrar")
    @SecurityRequirement(name = BEARER)
    @Operation(summary = "Confirmar el cobro", description = "Solo para pedidos con la cuenta pedida. Pasa al historial.")
    public PedidoResponse cobrar(@PathVariable Long id) {
        return pedidoService.marcarPagado(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = BEARER)
    @Operation(summary = "Eliminar un pedido")
    public void eliminar(@PathVariable Long id) {
        pedidoService.eliminar(id);
    }
}
