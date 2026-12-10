package com.izel.restaurante.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SeguridadApiTest extends ApiTestBase {

    @Test
    @DisplayName("La carta y las mesas son públicas")
    void endpointsPublicos() throws Exception {
        mvc.perform(get("/api/menu")).andExpect(status().isOk());
        mvc.perform(get("/api/mesas")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Sin token no se ven los pedidos (401)")
    void sinTokenNoHayAcceso() throws Exception {
        mvc.perform(get("/api/pedidos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/historial/hoy")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un token falso se rechaza")
    void tokenFalso() throws Exception {
        mvc.perform(conToken(get("/api/pedidos"), "esto.no.vale")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Login con contraseña incorrecta devuelve 401")
    void loginIncorrecto() throws Exception {
        mvc.perform(json(post("/api/auth/login"), """
                        {"username":"admin","password":"incorrecta"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Credenciales incorrectas"));
    }

    @Test
    @DisplayName("El login devuelve token y rol")
    void loginCorrecto() throws Exception {
        mvc.perform(json(post("/api/auth/login"), """
                        {"username":"cocina","password":"cocina123"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.rol").value("COCINA"));
    }

    @Test
    @DisplayName("Cocina ve los pedidos pero no la administración (403)")
    void cocinaNoEsAdmin() throws Exception {
        String token = tokenCocina();
        mvc.perform(conToken(get("/api/pedidos"), token)).andExpect(status().isOk());
        mvc.perform(conToken(get("/api/admin/historial/hoy"), token)).andExpect(status().isForbidden());
        mvc.perform(conToken(json(post("/api/admin/articulos"), """
                        {"nombre":"Hackeo","precio":1,"categoria":"BEBIDAS"}"""), token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Admin accede a todo")
    void adminAccedeATodo() throws Exception {
        String token = tokenAdmin();
        mvc.perform(conToken(get("/api/pedidos"), token)).andExpect(status().isOk());
        mvc.perform(conToken(get("/api/admin/historial/hoy"), token)).andExpect(status().isOk());
    }
}
