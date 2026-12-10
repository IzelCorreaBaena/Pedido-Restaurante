package com.izel.restaurante.api;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AdminApiTest extends ApiTestBase {

    @Test
    @DisplayName("Crear, editar y quitar un artículo de la carta")
    void crudArticulo() throws Exception {
        String admin = tokenAdmin();
        String creado = mvc.perform(conToken(json(post("/api/admin/articulos"), """
                        {"nombre":"Bienmesabe","descripcion":"Postre canario","precio":4.80,"categoria":"POSTRES"}"""), admin))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(creado, "$.id");

        mvc.perform(conToken(json(put("/api/admin/articulos/{id}", id), """
                        {"nombre":"Bienmesabe","descripcion":"Con helado","precio":5.20,"categoria":"POSTRES"}"""), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precio").value(5.20));

        mvc.perform(get("/api/menu")).andExpect(jsonPath("$[*].nombre", hasItem("Bienmesabe")));

        mvc.perform(conToken(delete("/api/admin/articulos/{id}", id), admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/menu")).andExpect(jsonPath("$[*].nombre", not(hasItem("Bienmesabe"))));
    }

    @Test
    @DisplayName("Un artículo con precio negativo o sin categoría no se acepta")
    void validacionArticulo() throws Exception {
        mvc.perform(conToken(json(post("/api/admin/articulos"), """
                        {"nombre":"","precio":-1}"""), tokenAdmin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.precio").exists())
                .andExpect(jsonPath("$.errores.categoria").exists());
    }

    @Test
    @DisplayName("Quitar un artículo ya pedido no rompe el pedido")
    void borradoLogico() throws Exception {
        long cerveza = idDeArticulo("Cerveza");
        crearPedido("Ana", 1, cerveza, 2);
        String admin = tokenAdmin();
        mvc.perform(conToken(delete("/api/admin/articulos/{id}", cerveza), admin)).andExpect(status().isNoContent());
        mvc.perform(conToken(get("/api/pedidos"), admin))
                .andExpect(jsonPath("$[0].lineas[0].nombre").value("Cerveza"));
    }

    @Test
    @DisplayName("Configurar el número de mesas")
    void configurarMesas() throws Exception {
        String admin = tokenAdmin();
        mvc.perform(conToken(json(put("/api/admin/mesas"), "{\"numMesas\":3}"), admin)).andExpect(status().isOk());
        mvc.perform(get("/api/mesas")).andExpect(jsonPath("$.mesas", contains(1, 2, 3)));

        mvc.perform(conToken(json(put("/api/admin/mesas"), "{\"numMesas\":8}"), admin)).andExpect(status().isOk());
        mvc.perform(get("/api/mesas")).andExpect(jsonPath("$.mesas", hasSize(8)));

        mvc.perform(conToken(json(put("/api/admin/mesas"), "{\"numMesas\":0}"), admin)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Admin puede forzar el estado de un pedido y limpiar el historial")
    void forzarEstadoYLimpiarHistorial() throws Exception {
        long id = crearPedido("Ana", 1, idDeArticulo("Cerveza"), 1);
        String admin = tokenAdmin();

        mvc.perform(conToken(json(put("/api/admin/pedidos/{id}/estado", id), "{\"estado\":\"PAGADO\"}"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PAGADO"))
                .andExpect(jsonPath("$.fechaPago").isNotEmpty());
        mvc.perform(conToken(get("/api/admin/historial/hoy"), admin)).andExpect(jsonPath("$.totalPedidos").value(1));

        mvc.perform(conToken(delete("/api/admin/historial"), admin)).andExpect(status().isNoContent());
        mvc.perform(conToken(get("/api/admin/historial/hoy"), admin)).andExpect(jsonPath("$.totalPedidos").value(0));
    }

    @Test
    @DisplayName("La documentación Swagger está disponible")
    void swagger() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Pedido Restaurante API"));
    }
}
