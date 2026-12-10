package com.izel.restaurante.controller;

import com.izel.restaurante.dto.ArticuloResponse;
import com.izel.restaurante.dto.MesasResponse;
import com.izel.restaurante.service.CartaService;
import com.izel.restaurante.service.MesaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Carta y mesas (público)")
public class CartaController {

    private final CartaService cartaService;
    private final MesaService mesaService;

    public CartaController(CartaService cartaService, MesaService mesaService) {
        this.cartaService = cartaService;
        this.mesaService = mesaService;
    }

    @GetMapping("/menu")
    @Operation(summary = "Carta del restaurante")
    public List<ArticuloResponse> menu() {
        return cartaService.listarCarta();
    }

    @GetMapping("/mesas")
    @Operation(summary = "Números de las mesas disponibles")
    public MesasResponse mesas() {
        return mesaService.listarActivas();
    }
}
