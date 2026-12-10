package com.izel.restaurante.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Base de los tests de integración: arranca la aplicación completa con H2,
 * seguridad incluida, y deshace los cambios de cada test (@Transactional).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class ApiTestBase {

    @Autowired
    protected MockMvc mvc;

    protected String login(String usuario, String password) throws Exception {
        String respuesta = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}""".formatted(usuario, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    protected String tokenAdmin() throws Exception {
        return login("admin", "admin123");
    }

    protected String tokenCocina() throws Exception {
        return login("cocina", "cocina123");
    }

    protected static MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder peticion, String token) {
        return peticion.header("Authorization", "Bearer " + token);
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder peticion, String cuerpo) {
        return peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    /** Crea un pedido como cliente y devuelve su id. */
    protected long crearPedido(String cliente, int mesa, long articuloId, int cantidad) throws Exception {
        String respuesta = mvc.perform(json(post("/api/pedidos"), """
                        {"nombreCliente":"%s","mesa":%d,"lineas":[{"articuloId":%d,"cantidad":%d}]}"""
                        .formatted(cliente, mesa, articuloId, cantidad)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(respuesta, "$.id")).longValue();
    }

    protected long idDeArticulo(String nombre) throws Exception {
        String carta = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/menu"))
                .andReturn().getResponse().getContentAsString();
        java.util.List<Number> ids = JsonPath.read(carta, "$[?(@.nombre == '" + nombre + "')].id");
        return ids.getFirst().longValue();
    }
}
