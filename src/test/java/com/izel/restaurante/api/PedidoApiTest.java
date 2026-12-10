package com.izel.restaurante.api;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PedidoApiTest extends ApiTestBase {

    @Test
    @DisplayName("Flujo completo: pedir → cocina avanza → pedir cuenta → cobrar → historial")
    void flujoCompleto() throws Exception {
        long papas = idDeArticulo("Papas arrugadas");   // 4.50
        long id = crearPedido("Ana", 2, papas, 2);       // 9.00 + 0.63 IGIC
        String cocina = tokenCocina();

        mvc.perform(conToken(post("/api/pedidos/{id}/avanzar", id), cocina))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("LISTO_PARA_ENTREGAR"));
        mvc.perform(conToken(post("/api/pedidos/{id}/avanzar", id), cocina))
                .andExpect(jsonPath("$.estado").value("ENTREGADO"));

        mvc.perform(json(post("/api/pedidos/{id}/cuenta", id), """
                        {"metodoPago":"EFECTIVO"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CUENTA_PEDIDA"));

        mvc.perform(conToken(post("/api/pedidos/{id}/cobrar", id), cocina))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PAGADO"));

        // Ya no aparece en cocina, sí en el historial del día
        mvc.perform(conToken(get("/api/pedidos"), cocina)).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(conToken(get("/api/admin/historial/hoy"), tokenAdmin()))
                .andExpect(jsonPath("$.totalPedidos").value(1))
                .andExpect(jsonPath("$.totalVentas").value(9.63))
                .andExpect(jsonPath("$.pagosEfectivo").value(1));
    }

    @Test
    @DisplayName("Los precios los pone el servidor, no el cliente")
    void precioLoPoneElServidor() throws Exception {
        long pizza = idDeArticulo("Pizza Margarita"); // 9.00
        mvc.perform(json(post("/api/pedidos"), """
                        {"nombreCliente":"Pillo","mesa":1,"lineas":[{"articuloId":%d,"cantidad":1,"precio":0.01}]}"""
                        .formatted(pizza)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal").value(9.00))
                .andExpect(jsonPath("$.igic").value(0.63))
                .andExpect(jsonPath("$.total").value(9.63));
    }

    @Test
    @DisplayName("El mismo cliente en la misma mesa amplía su pedido abierto")
    void ampliaPedidoAbierto() throws Exception {
        long papas = idDeArticulo("Papas arrugadas");
        long postre = idDeArticulo("Quesillo");
        long primero = crearPedido("Luis", 4, papas, 1);
        long segundo = crearPedido("luis", 4, postre, 1);

        org.assertj.core.api.Assertions.assertThat(segundo).isEqualTo(primero);
        mvc.perform(conToken(get("/api/pedidos"), tokenCocina()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].lineas", hasSize(2)));
    }

    @Test
    @DisplayName("Si no da nombre, se usa el de la mesa")
    void nombrePorDefecto() throws Exception {
        long agua = idDeArticulo("Agua mineral");
        mvc.perform(json(post("/api/pedidos"), """
                        {"mesa":6,"lineas":[{"articuloId":%d,"cantidad":1}]}""".formatted(agua)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombreCliente").value("Mesa 6"));
    }

    @Test
    @DisplayName("Validación: pedido vacío o mesa 0 → 400 con los errores por campo")
    void validacion() throws Exception {
        mvc.perform(json(post("/api/pedidos"), """
                        {"mesa":0,"lineas":[]}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.mesa").exists())
                .andExpect(jsonPath("$.errores.lineas").exists());
    }

    @Test
    @DisplayName("Mesa o artículo inexistentes → 404")
    void recursosInexistentes() throws Exception {
        long agua = idDeArticulo("Agua mineral");
        mvc.perform(json(post("/api/pedidos"), """
                        {"mesa":99,"lineas":[{"articuloId":%d,"cantidad":1}]}""".formatted(agua)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La mesa 99 no existe"));
        mvc.perform(json(post("/api/pedidos"), """
                        {"mesa":1,"lineas":[{"articuloId":9999,"cantidad":1}]}"""))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Cobrar sin cuenta pedida → 409")
    void cobrarSinCuenta() throws Exception {
        long id = crearPedido("Eva", 3, idDeArticulo("Cerveza"), 1);
        mvc.perform(conToken(post("/api/pedidos/{id}/cobrar", id), tokenCocina()))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("JSON mal formado → 400")
    void jsonMalFormado() throws Exception {
        mvc.perform(json(post("/api/pedidos"), "{esto no es json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Eliminar un pedido devuelve 204 y luego 404")
    void eliminar() throws Exception {
        long id = crearPedido("Sara", 1, idDeArticulo("Cerveza"), 1);
        String token = tokenCocina();
        mvc.perform(conToken(delete("/api/pedidos/{id}", id), token)).andExpect(status().isNoContent());
        mvc.perform(conToken(delete("/api/pedidos/{id}", id), token)).andExpect(status().isNotFound());
    }
}
