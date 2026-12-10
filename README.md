# 🍽️ Pedido Restaurante

[![CI](https://github.com/IzelCorreaBaena/Pedido-Restaurante/actions/workflows/ci.yml/badge.svg)](https://github.com/IzelCorreaBaena/Pedido-Restaurante/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1)
![Docker](https://img.shields.io/badge/Docker-listo-2496ED)
[![Demo](https://img.shields.io/badge/demo-online-brightgreen)](https://pedido-restaurante-production.up.railway.app)

Aplicación web para gestionar los pedidos de un restaurante, con tres perfiles:

- **Cliente** (sin registro): consulta la carta, hace su pedido desde la mesa y pide la cuenta.
- **Cocina** (con login): ve los pedidos en tiempo real, los avanza de estado y confirma los cobros.
- **Administración** (con login): gestiona la carta y las mesas, corrige pedidos y consulta las ventas del día.

Backend con **API REST en Spring Boot**, seguridad con **JWT y roles**, persistencia con **JPA (H2 en desarrollo / MySQL en producción)**, **33 tests automáticos**, documentación con **Swagger** e integración continua con **GitHub Actions**.

### 🔗 [Ver la demo online](https://pedido-restaurante-production.up.railway.app)

Desplegada en Railway con MySQL. Usuarios de prueba: `cocina / cocina123` y `admin / admin123`.
Al estar en un plan gratuito, la primera visita puede tardar unos segundos mientras la app arranca.

📄 API documentada: [Swagger UI](https://pedido-restaurante-production.up.railway.app/swagger-ui.html)

![Carta del cliente](docs/capturas/01-carta.png)

| Panel de cocina | Panel de administración |
|---|---|
| ![Cocina](docs/capturas/03-cocina.png) | ![Admin](docs/capturas/05-admin.png) |

---

## ✨ Funcionalidades

### 👤 Cliente
- Carta agrupada por categorías (entrantes, principales, postres, bebidas)
- Carrito con cantidades y desglose de **subtotal, IGIC (7 %) y total**
- Si el mismo cliente vuelve a pedir en la misma mesa, los platos se **añaden a su pedido abierto**
- Pedir la cuenta eligiendo tarjeta o efectivo

### 👨‍🍳 Cocina
- Panel que se actualiza solo cada 5 segundos
- Flujo de estados: `En preparación → Listo para entregar → Entregado`
- Avisos de las mesas que han pedido la cuenta y botón para confirmar el cobro

### 🛠️ Administración
- Alta, edición y baja de platos (la baja es lógica: los pedidos antiguos los conservan)
- Configuración del número de mesas
- Cambio manual del estado de un pedido
- Resumen del día: ventas, pedidos cobrados y reparto tarjeta/efectivo

---

## 🛠️ Tecnologías

| Capa | Tecnología |
|------|-----------|
| Lenguaje | Java 21 |
| Framework | Spring Boot 4.2 (Web MVC, Data JPA, Validation) |
| Seguridad | Spring Security + OAuth2 Resource Server (JWT HS256), BCrypt |
| Base de datos | H2 (desarrollo y tests) · MySQL 8 (producción) |
| Documentación API | springdoc-openapi (Swagger UI) |
| Tests | JUnit 5, AssertJ, MockMvc, Spring Boot Test |
| Frontend | HTML5, CSS3, JavaScript (vanilla, sin frameworks) |
| DevOps | Maven, Docker (multi-stage), Docker Compose, GitHub Actions |

---

## 🏗️ Arquitectura

Arquitectura en capas clásica de Spring:

```
controller  →  service  →  repository  →  base de datos
   (DTOs)      (lógica)     (Spring Data JPA)
```

```
src/main/java/com/izel/restaurante/
├── controller/   # Endpoints REST: Auth, Carta, Pedido, Admin
├── service/      # Casos de uso y transacciones
├── repository/   # Interfaces Spring Data JPA
├── model/        # Entidades JPA con las reglas de negocio (Pedido, Mesa, Articulo...)
├── dto/          # Objetos de entrada/salida de la API (records) con validación
├── security/     # Configuración de Spring Security y emisión de JWT
├── exception/    # Excepciones propias + manejador global (Problem Details)
└── config/       # Swagger, datos iniciales, reloj
```

### Modelo de datos

```mermaid
erDiagram
    MESAS ||--o{ PEDIDOS : tiene
    PEDIDOS ||--|{ LINEAS_PEDIDO : contiene
    ARTICULOS ||--o{ LINEAS_PEDIDO : aparece_en
    MESAS {
        bigint id PK
        int numero UK
        boolean activa
    }
    PEDIDOS {
        bigint id PK
        bigint mesa_id FK
        varchar nombre_cliente
        varchar estado
        varchar metodo_pago
        datetime fecha_creacion
        datetime fecha_pago
    }
    LINEAS_PEDIDO {
        bigint id PK
        bigint pedido_id FK
        bigint articulo_id FK
        int cantidad
        decimal precio_unitario
    }
    ARTICULOS {
        bigint id PK
        varchar nombre
        varchar descripcion
        decimal precio
        varchar categoria
        boolean activo
    }
    USUARIOS {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar nombre
        varchar rol
        boolean activo
    }
```

### Decisiones técnicas

- **Los precios los calcula el servidor.** El cliente solo envía `articuloId` y `cantidad`; así nadie puede manipular el precio desde el navegador.
- **`BigDecimal` para el dinero**, con redondeo `HALF_UP` a céntimos (nunca `double`).
- **Precio congelado en cada línea**: si cambia la carta, los pedidos ya hechos no varían.
- **Reglas de negocio dentro de la entidad `Pedido`** (no se puede cobrar sin pedir la cuenta, ni añadir platos a un pedido cerrado…), probadas con tests unitarios sin Spring.
- **API sin estado con JWT**: el token lleva el rol (`ADMIN` o `COCINA`) y Spring Security protege cada ruta según ese rol.
- **Errores uniformes** con el estándar *Problem Details* (RFC 9457) y los códigos HTTP correctos: 400, 401, 403, 404 y 409.
- **`@EntityGraph`** en las consultas de pedidos para evitar el problema N+1.
- **Frontend protegido contra XSS**: todo el texto dinámico se escapa antes de pintarlo.

---

## 🚀 Cómo ejecutarlo

### Opción 1 — Desarrollo (sin instalar nada más que Java 21)

```bash
git clone https://github.com/IzelCorreaBaena/Pedido-Restaurante.git
cd Pedido-Restaurante
./mvnw spring-boot:run        # en Windows: mvnw.cmd spring-boot:run
```

Arranca con una base de datos H2 en memoria y datos de ejemplo.

| | URL |
|---|---|
| Aplicación | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Consola H2 | http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:restaurantedb`, usuario `sa`) |

**Usuarios de demo:**

| Usuario | Contraseña | Rol |
|---|---|---|
| `cocina` | `cocina123` | Cocina |
| `admin` | `admin123` | Administración |

### Opción 2 — Con Docker y MySQL (como en producción)

```bash
docker compose up --build
```

Levanta MySQL 8 y la aplicación con el perfil `prod` en http://localhost:8080.

### Tests

```bash
./mvnw test
```

---

## ☁️ Desplegar en Railway

1. Crea un proyecto en [Railway](https://railway.com) → **Deploy from GitHub repo** y elige este repositorio (detecta el `Dockerfile`).
2. Añade un servicio **MySQL** al proyecto.
3. En las variables de la aplicación define:

| Variable | Valor |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}` |
| `DB_USER` | `${{MySQL.MYSQLUSER}}` |
| `DB_PASSWORD` | `${{MySQL.MYSQLPASSWORD}}` |
| `JWT_SECRET` | una cadena aleatoria de 32 caracteres o más |
| `ADMIN_PASSWORD` / `COCINA_PASSWORD` | (opcional) contraseñas de los usuarios iniciales |

4. En **Settings → Networking** genera un dominio público. El puerto se toma solo de la variable `PORT`.

---

## 📡 API REST

Documentación interactiva completa en `/swagger-ui.html`.

| Método | Endpoint | Acceso | Descripción |
|--------|----------|--------|-------------|
| `POST` | `/api/auth/login` | Público | Login del personal, devuelve un JWT |
| `GET` | `/api/menu` | Público | Carta |
| `GET` | `/api/mesas` | Público | Mesas disponibles |
| `POST` | `/api/pedidos` | Público | Hacer (o ampliar) un pedido |
| `POST` | `/api/pedidos/{id}/cuenta` | Público | Pedir la cuenta |
| `GET` | `/api/pedidos` | Cocina, Admin | Pedidos activos |
| `POST` | `/api/pedidos/{id}/avanzar` | Cocina, Admin | Avanzar estado en cocina |
| `POST` | `/api/pedidos/{id}/cobrar` | Cocina, Admin | Confirmar el cobro |
| `DELETE` | `/api/pedidos/{id}` | Cocina, Admin | Eliminar un pedido |
| `POST` | `/api/admin/articulos` | Admin | Añadir plato |
| `PUT` | `/api/admin/articulos/{id}` | Admin | Editar plato |
| `DELETE` | `/api/admin/articulos/{id}` | Admin | Quitar plato de la carta |
| `PUT` | `/api/admin/mesas` | Admin | Configurar número de mesas |
| `PUT` | `/api/admin/pedidos/{id}/estado` | Admin | Cambiar estado manualmente |
| `GET` | `/api/admin/historial/hoy` | Admin | Resumen de ventas del día |
| `DELETE` | `/api/admin/historial` | Admin | Limpiar historial |

Ejemplo:

```bash
curl -X POST http://localhost:8080/api/pedidos \
  -H "Content-Type: application/json" \
  -d '{"nombreCliente":"Ana","mesa":2,"lineas":[{"articuloId":1,"cantidad":2}]}'
```

---

## 🔄 Ciclo de vida de un pedido

```mermaid
stateDiagram-v2
    [*] --> EN_PREPARACION: el cliente pide
    EN_PREPARACION --> LISTO_PARA_ENTREGAR: cocina
    LISTO_PARA_ENTREGAR --> ENTREGADO: cocina
    EN_PREPARACION --> CUENTA_PEDIDA: el cliente pide la cuenta
    LISTO_PARA_ENTREGAR --> CUENTA_PEDIDA: el cliente pide la cuenta
    ENTREGADO --> CUENTA_PEDIDA: el cliente pide la cuenta
    CUENTA_PEDIDA --> PAGADO: cocina/admin confirma el cobro
    PAGADO --> [*]: pasa al historial
```

---

## 🧪 Tests

33 tests que se ejecutan en cada *push* con GitHub Actions:

- **Unitarios** (`PedidoTest`): cálculo del IGIC y redondeos, agrupación de líneas, transiciones de estado válidas e inválidas.
- **Integración** (`*ApiTest`): arrancan la aplicación completa y prueban la API por HTTP, incluida la seguridad (401/403 por rol), la validación, el flujo completo de un pedido y que el cliente no pueda fijar el precio.

---

## 📱 Responsive

<img src="docs/capturas/07-movil.png" alt="Vista móvil" width="280">

---

## 👥 Equipo y reparto del trabajo

El proyecto empezó en febrero de 2026 como trabajo en pareja y después lo he seguido desarrollando yo para dejarlo listo como proyecto de portfolio. Este es el reparto real, según el historial de commits:

### Izel Correa Baena — [@IzelCorreaBaena](https://github.com/IzelCorreaBaena)
- Creación del proyecto Spring Boot y primera versión del modelo, el controlador REST y la web
- Flujo de estados del pedido (`avanzarEstado`) y su integración en el frontend
- Persistencia en ficheros JSON de la primera versión y corrección de errores del controlador y del `script.js`
- Diseño del nuevo modelo de datos con entidades JPA (mesas, artículos, pedidos, líneas y usuarios)
- Planificación de la evolución del proyecto: migración a base de datos, seguridad con JWT y despliegue
- Dirección de la versión final, integración de los cambios y despliegue en Railway con MySQL

### Joaquín — [@Haise232](https://github.com/Haise232)
- Diseño visual de la aplicación: hoja de estilos global y tema (base del aspecto actual)
- Panel de administración: gestión de mesas, del menú y de los pedidos
- Ventanas modales propias para confirmar, editar artículos y cambiar estados
- Historial de pedidos y estadísticas diarias de ventas
- Mejoras de la vista del cliente: carrito, emojis de los platos y relación pedido–mesa

### Asistente de IA (Claude, de Anthropic)
Usado como herramienta de desarrollo, con los cambios revisados e integrados mediante *pull requests*:
- Primera versión del README y corrección de errores (junio 2026)
- Reestructuración para la versión 1.0 (diciembre 2026): finalización de la migración a JPA, arquitectura por capas con DTOs y validación, Spring Security con JWT y roles, cálculo de importes con `BigDecimal` en el servidor, corrección de vulnerabilidades (precios enviados por el cliente y XSS), 33 tests, CI con GitHub Actions, Docker, Swagger y adaptación del frontend a la nueva API

### Historia del proyecto

| Fecha | Versión | Qué cambió |
|---|---|---|
| Febrero 2026 | 0.1 | Primera versión funcional en pareja: carta, cocina, administración y persistencia en JSON |
| Junio 2026 | 0.2 | README, corrección de errores y diseño de las entidades JPA |
| Diciembre 2026 | 1.0 | Base de datos MySQL, seguridad con JWT, tests, Docker, CI y despliegue en Railway |

---

## 📬 Contacto

**Izel Correa Baena** — Estudiante de DAM en el CIFP Villa de Agüimes (Gran Canaria)

[GitHub](https://github.com/IzelCorreaBaena) · [LinkedIn](https://www.linkedin.com/in/izel-correa)
