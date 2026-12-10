package com.izel.restaurante.config;

import com.izel.restaurante.model.Articulo;
import com.izel.restaurante.model.Categoria;
import com.izel.restaurante.model.Rol;
import com.izel.restaurante.model.Usuario;
import com.izel.restaurante.repository.ArticuloRepository;
import com.izel.restaurante.repository.UsuarioRepository;
import com.izel.restaurante.service.MesaService;
import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Carga datos de ejemplo la primera vez que arranca la aplicación (es idempotente). */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final ArticuloRepository articulos;
    private final UsuarioRepository usuarios;
    private final MesaService mesaService;
    private final PasswordEncoder passwordEncoder;
    private final String passwordAdmin;
    private final String passwordCocina;

    public DataInitializer(ArticuloRepository articulos, UsuarioRepository usuarios, MesaService mesaService,
                           PasswordEncoder passwordEncoder,
                           @Value("${app.usuarios.admin.password}") String passwordAdmin,
                           @Value("${app.usuarios.cocina.password}") String passwordCocina) {
        this.articulos = articulos;
        this.usuarios = usuarios;
        this.mesaService = mesaService;
        this.passwordEncoder = passwordEncoder;
        this.passwordAdmin = passwordAdmin;
        this.passwordCocina = passwordCocina;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (mesaService.todas().isEmpty()) {
            mesaService.configurar(6);
            log.info("Creadas 6 mesas de ejemplo");
        }
        if (articulos.count() == 0) {
            articulos.saveAll(cartaDeEjemplo());
            log.info("Cargada la carta de ejemplo");
        }
        crearUsuarioSiNoExiste("admin", passwordAdmin, "Administración", Rol.ADMIN);
        crearUsuarioSiNoExiste("cocina", passwordCocina, "Cocina", Rol.COCINA);
    }

    private void crearUsuarioSiNoExiste(String username, String password, String nombre, Rol rol) {
        if (!usuarios.existsByUsername(username)) {
            usuarios.save(new Usuario(username, passwordEncoder.encode(password), nombre, rol));
            log.info("Creado el usuario '{}' con rol {}", username, rol);
        }
    }

    private static List<Articulo> cartaDeEjemplo() {
        return List.of(
                new Articulo("Papas arrugadas", "Con mojo rojo y mojo verde", new BigDecimal("4.50"), Categoria.ENTRANTES),
                new Articulo("Croquetas caseras", "De jamón, 6 unidades", new BigDecimal("6.00"), Categoria.ENTRANTES),
                new Articulo("Ensalada mediterránea", "Tomate, queso fresco, aceitunas y orégano", new BigDecimal("7.50"), Categoria.ENTRANTES),
                new Articulo("Hamburguesa Deluxe", "Ternera, queso cheddar y bacon", new BigDecimal("10.50"), Categoria.PRINCIPALES),
                new Articulo("Pizza Margarita", "Tomate, mozzarella y albahaca", new BigDecimal("9.00"), Categoria.PRINCIPALES),
                new Articulo("Pescado del día", "A la plancha con verduras", new BigDecimal("14.00"), Categoria.PRINCIPALES),
                new Articulo("Quesillo", "Postre canario tradicional", new BigDecimal("4.00"), Categoria.POSTRES),
                new Articulo("Tarta de queso", "Con mermelada de frutos rojos", new BigDecimal("4.50"), Categoria.POSTRES),
                new Articulo("Agua mineral", "50 cl", new BigDecimal("1.50"), Categoria.BEBIDAS),
                new Articulo("Refresco", "Lata 33 cl", new BigDecimal("2.20"), Categoria.BEBIDAS),
                new Articulo("Cerveza", "Caña 33 cl", new BigDecimal("2.50"), Categoria.BEBIDAS));
    }
}
