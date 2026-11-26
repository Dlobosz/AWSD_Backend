# AWSDCraft.cl — Backend (API REST)

API REST de la tienda de teclados mecánicos **AWSDCraft.cl**, construida con **Spring Boot 3.4**, **Spring Security + JWT**, **Spring Data JPA** y **MySQL**, documentada con **Swagger / OpenAPI 3**.

Proyecto de la **Evaluación Parcial 3** de la asignatura **DSY1104 – Desarrollo Fullstack II** (Duoc UC).

- Frontend React que consume esta API: <https://github.com/Dlobosz/AWSDCraft>
- Documentación interactiva una vez levantado: <http://localhost:8090/swagger-ui.html>

---

## Tecnologías

| Componente | Tecnología |
| --- | --- |
| Lenguaje | Java 21 |
| Framework | Spring Boot 3.4.1 (Web, Data JPA, Validation, Security) |
| Base de datos | MySQL 8 (perfil `mysql`) / H2 en memoria (perfil `dev`) |
| ORM | Hibernate / JPA |
| Seguridad | Spring Security + JSON Web Token (jjwt 0.12.6) + BCrypt |
| Documentación | springdoc-openapi 2.8.6 (Swagger UI) |
| Pruebas | JUnit 5, Spring Boot Test, MockMvc, AssertJ |
| Build | Maven (incluye el wrapper `mvnw`, no hace falta instalar Maven) |

---

## Requisitos

- **JDK 21** o superior (`java -version`).
- **MySQL 8** en ejecución en `localhost:3306` (solo para el perfil `mysql`).
- No se necesita instalar Maven: el proyecto trae el *Maven Wrapper*.

---

## Puesta en marcha

### Opción A — con MySQL (configuración de la entrega)

1. Crear la base de datos (una sola vez), desde MySQL Workbench o la consola:

   ```sql
   CREATE DATABASE awsdcraft CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

   Las tablas las crea Hibernate automáticamente al arrancar (`spring.jpa.hibernate.ddl-auto=update`).

2. Indicar las credenciales. Si tu MySQL usa `root` / `root` no hay que tocar nada; si no, define las variables de entorno antes de arrancar (PowerShell):

   ```powershell
   $env:DB_USUARIO = "root"
   $env:DB_PASSWORD = "tu_password"
   ```

3. Arrancar:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

### Opción B — sin instalar nada (base H2 en memoria)

Útil para revisar la API en un equipo donde todavía no está instalado MySQL:

```powershell
.\mvnw.cmd spring-boot:run -D"spring-boot.run.profiles=dev"
```

La base se crea al arrancar y se borra al detener la aplicación. Consola web: <http://localhost:8090/h2-console>.

### Verificar

| Qué | Dónde |
| --- | --- |
| API | <http://localhost:8090/api/v1/productos> |
| Swagger UI | <http://localhost:8090/swagger-ui.html> |
| Especificación OpenAPI | <http://localhost:8090/v3/api-docs> |

### Pruebas

```powershell
.\mvnw.cmd test
```

39 pruebas: reglas del dominio (precios, stock, estados, validación de RUN) y pruebas de integración de toda la API sobre H2 (autenticación, roles, compra, reglas de borrado y códigos de error).

### Colección de Postman

La carpeta [`postman/`](postman) trae la colección **AWSDCraft API REST v1** con 62 peticiones que recorren los 29 endpoints, cada una con sus pruebas automáticas (87 en total): login de los tres roles, renovación y revocación del token, CRUD de productos, categorías y usuarios, compra, pago rechazado, cambios de estado, permisos por rol (401 / 403) y errores de la API.

1. En Postman: **Import** → `postman/AWSDCraft-API.postman_collection.json`.
2. Con el backend corriendo, abrir la colección y presionar **Run** (Collection Runner). Las peticiones van en orden: los tokens se guardan solos en variables de la colección después de cada login.
3. La colección crea y elimina sus propios datos de prueba, así que se puede ejecutar varias veces seguidas.

También se puede ejecutar desde la terminal con [Newman](https://www.npmjs.com/package/newman):

```powershell
npx newman run postman/AWSDCraft-API.postman_collection.json
```

La variable `baseUrl` (por defecto `http://localhost:8090/api/v1`) permite apuntar la colección a otro servidor.

---

## Usuarios de prueba

Se crean solos la primera vez que arranca la aplicación (clase `DatosIniciales`), junto con las 5 categorías y los 12 productos del catálogo.

| Correo | Contraseña | Rol | Acceso |
| --- | --- | --- | --- |
| diegolobos@gmail.com | `Admin123` | ADMIN | Acceso total |
| camila.reyes@duoc.cl | `Vende123` | VENDEDOR | Lista y detalle de productos y de órdenes |
| javier.munoz@gmail.com | `Clien123` | CLIENTE | Tienda y sus propias compras |

---

## Modelo de datos

```
USUARIO ----<  BOLETA ----< DETALLE_BOLETA >---- PRODUCTO >---- CATEGORIA
                                                    
REFRESH_TOKEN >---- USUARIO
```

| Tabla | Descripción | Relaciones |
| --- | --- | --- |
| `usuario` | Personas del sistema, con su rol y su contraseña cifrada (BCrypt). | 1 : N con `boleta` |
| `categoria` | Categorías del catálogo (teclados, kits, keycaps, switches, accesorios). | 1 : N con `producto` |
| `producto` | Artículos a la venta: precio, descuento, stock y stock crítico. | N : 1 con `categoria` |
| `boleta` | Compra realizada: datos de despacho, total y estado. | N : 1 con `usuario` (opcional: admite compras de invitado), 1 : N con `detalle_boleta` |
| `detalle_boleta` | Línea de la boleta. Guarda copia del nombre y el precio del producto al momento de comprar. | N : 1 con `boleta` y con `producto` |
| `refresh_token` | Tokens de renovación vigentes, para poder revocarlos al cerrar sesión. | N : 1 con `usuario` |

**Estados de una boleta:** `PAGADA` → `ENVIADA` → `ANULADA`, más `RECHAZADA` (pago no aceptado). Anular una boleta repone el stock; rechazada y anulada son estados finales.

---

## Endpoints

Todas las rutas van bajo el prefijo de versión **`/api/v1`**.

### Autenticación — `/api/v1/auth`

| Método | Ruta | Descripción | Acceso |
| --- | --- | --- | --- |
| POST | `/auth/login` | Inicia sesión y devuelve `accessToken`, `refreshToken` y el usuario. | Público |
| POST | `/auth/registro` | Crea una cuenta con rol CLIENTE y deja la sesión iniciada. | Público |
| POST | `/auth/refresh` | Entrega un nuevo par de tokens a partir del refresh token. | Público |
| POST | `/auth/logout` | Revoca el refresh token. | Público |
| GET | `/auth/perfil` | Datos del usuario dueño del token. | Autenticado |

### Productos — `/api/v1/productos`

| Método | Ruta | Descripción | Acceso |
| --- | --- | --- | --- |
| GET | `/productos` | Catálogo. Filtros: `?categoria=`, `?q=`, `?destacados=true`, `?ofertas=true`. | Público |
| GET | `/productos/{id}` | Detalle de un producto. | Público |
| GET | `/productos/criticos` | Productos con stock bajo el mínimo. | ADMIN |
| POST | `/productos` | Crea un producto. | ADMIN |
| PUT | `/productos/{id}` | Actualiza un producto. | ADMIN |
| DELETE | `/productos/{id}` | Elimina un producto que nunca se ha vendido (si aparece en una boleta responde 409; para retirarlo de la venta se deja su stock en 0). | ADMIN |

### Categorías — `/api/v1/categorias`

| Método | Ruta | Descripción | Acceso |
| --- | --- | --- | --- |
| GET | `/categorias` | Lista con la cantidad de productos de cada una. | Público |
| GET | `/categorias/{id}` | Detalle por id. | Público |
| GET | `/categorias/slug/{slug}` | Detalle por slug (`teclados`, `kits`…). | Público |
| POST / PUT / DELETE | `/categorias`, `/categorias/{id}` | Mantenedor. No se puede borrar una categoría con productos. | ADMIN |

### Boletas — `/api/v1/boletas`

| Método | Ruta | Descripción | Acceso |
| --- | --- | --- | --- |
| POST | `/boletas` | Registra una compra. Recibe solo `productoId` y `cantidad`, y `metodoPago` = `credito`, `debito` o `rechazada` (tarjeta de prueba que deja la boleta RECHAZADA). | Público (también invitados) |
| GET | `/boletas` | Todas las órdenes. Filtro `?estado=`. | ADMIN, VENDEDOR |
| GET | `/boletas/mis-boletas` | Compras del usuario autenticado. | Autenticado |
| GET | `/boletas/{id}` | Detalle. Un cliente solo ve las suyas. | Autenticado |
| PATCH | `/boletas/{id}/estado` | Cambia el estado (al anular repone stock). | ADMIN |
| DELETE | `/boletas/{id}` | Elimina boletas rechazadas o anuladas. | ADMIN |

### Usuarios y reportes

| Método | Ruta | Descripción | Acceso |
| --- | --- | --- | --- |
| GET / POST / PUT / DELETE | `/usuarios`, `/usuarios/{id}` | Mantenedor de usuarios. | ADMIN |
| GET | `/reportes/resumen` | Ventas, inventario por categoría, más vendidos y stock crítico. | ADMIN |

### Códigos de respuesta

| Código | Cuándo |
| --- | --- |
| 200 / 201 / 204 | Operación correcta (consulta / creación / eliminación) |
| 400 | Validación fallida (el cuerpo trae `errores` con el detalle campo por campo), JSON mal formado o id que no es número |
| 401 | Falta el token, es inválido o expiró; credenciales o refresh token incorrectos |
| 403 | El rol del usuario no tiene permiso |
| 404 | El recurso no existe o la ruta no es parte de la API |
| 405 | La ruta existe, pero no acepta ese método HTTP (la cabecera `Allow` indica los permitidos) |
| 409 | Regla de negocio: stock insuficiente, dato duplicado, transición de estado no permitida, borrar un producto con ventas o una categoría con productos |
| 415 | El cuerpo no se envió como JSON |
| 500 | Error inesperado del servidor (queda registrado en el log) |

Todos los errores comparten el mismo formato:

```json
{
  "instante": "2026-11-26T00:21:22.587",
  "estado": 409,
  "error": "Conflicto",
  "mensaje": "Stock insuficiente de Cable USB-C Coiled Celeste: quedan 2 unidades y pediste 999.",
  "ruta": "/api/v1/boletas"
}
```

---

## Seguridad

- **Autenticación por token:** el login devuelve un **access token** (JWT, 15 minutos) que viaja en la cabecera `Authorization: Bearer <token>`, y un **refresh token** (7 días) guardado en la base de datos.
- **Rotación y revocación:** cada uso del refresh token lo invalida y entrega uno nuevo; el logout lo borra del servidor.
- **Sin sesiones:** la API es *stateless*, cada petición se identifica por su propio token.
- **Contraseñas cifradas** con BCrypt; nunca se devuelven en las respuestas.
- **Autorización por rol** en dos niveles: reglas de rutas en `SeguridadConfig` y `@PreAuthorize` en cada método de los controladores.
- **CORS** limitado a los orígenes del frontend (`http://localhost:5173` por defecto).

### Probar endpoints protegidos en Swagger

1. `POST /api/v1/auth/login` con uno de los usuarios de prueba.
2. Copiar el `accessToken` de la respuesta.
3. Botón **Authorize** (arriba a la derecha) y pegarlo.
4. Ya se pueden ejecutar los endpoints de ADMIN o VENDEDOR.

---

## Estructura del proyecto

```
src/main/java/cl/awsdcraft/backend/
├── AwsdcraftBackendApplication.java   # Arranque
├── config/
│   ├── SeguridadConfig.java            # Spring Security, CORS, reglas por ruta
│   ├── OpenApiConfig.java              # Swagger / OpenAPI
│   └── DatosIniciales.java             # Usuarios, categorías y catálogo de partida
├── dominio/                            # Entidades JPA
│   ├── Usuario.java, Rol.java
│   ├── Categoria.java, Producto.java
│   ├── Boleta.java, DetalleBoleta.java, EstadoBoleta.java
│   └── RefreshToken.java
├── repositorio/                        # Interfaces Spring Data JPA (+ consultas JPQL)
├── dto/                                # Objetos de entrada y salida de la API
├── servicio/                           # Lógica de negocio
│   ├── ProductoServicio.java, CategoriaServicio.java
│   ├── UsuarioServicio.java, BoletaServicio.java
│   ├── AutenticacionServicio.java, ReporteServicio.java
│   └── ValidadorRun.java
├── seguridad/                          # JWT y UserDetails
│   ├── JwtServicio.java, JwtFiltro.java
│   └── UsuarioDetalles.java, UsuarioDetallesServicio.java
├── web/                                # Controladores REST
└── excepcion/                          # Excepciones y manejador global de errores

src/main/resources/
├── application.properties              # Configuración común
├── application-mysql.properties        # Perfil MySQL (por defecto)
└── application-dev.properties          # Perfil H2 en memoria

src/test/java/                          # 39 pruebas (dominio + integración de la API)

postman/                                # Colección de Postman con pruebas de los 29 endpoints
```

---

## Integración con el frontend

El frontend React apunta a esta API mediante la variable `VITE_API_URL` de su archivo `.env`:

```
VITE_API_URL=http://localhost:8090/api/v1
```

Orden para levantar todo el sistema:

1. MySQL en ejecución.
2. Backend: `.\mvnw.cmd spring-boot:run` → <http://localhost:8090>
3. Frontend: `npm run dev` → <http://localhost:5173>

El carrito vive en el navegador, pero al pagar solo se envían **id de producto y cantidad**: el backend toma el precio vigente de la base de datos, valida y descuenta el stock. Así el precio no se puede alterar desde el navegador.
