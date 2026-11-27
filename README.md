# AWSDCraft.cl — Backend (API REST)

API REST de la tienda de teclados mecánicos **AWSDCraft.cl**: Spring Boot 3.4, Spring Security + JWT, Spring Data JPA, MySQL y Swagger.

Evaluación Parcial 3 — DSY1104 Desarrollo Fullstack II (Duoc UC).

- Frontend que consume esta API: <https://github.com/Dlobosz/AWSDCraft>
- Swagger (con el backend corriendo): <http://localhost:8090/swagger-ui.html>

## Tecnologías

Java 21 · Spring Boot 3.4.1 (Web, Data JPA, Validation, Security) · MySQL 8 · jjwt 0.12.6 + BCrypt · springdoc-openapi 2.8.6 · JUnit 5 + MockMvc · Maven Wrapper (`mvnw`).

## Estructura (controller → service → repository)

```
src/main/java/cl/awsdcraft/backend/
├── controller/   Controladores REST: reciben la petición HTTP y llaman al servicio
├── service/      Lógica de negocio (precios, stock, estados, reglas de borrado)
├── repository/   Acceso a la base de datos (Spring Data JPA)
├── model/        Entidades JPA = tablas de MySQL
├── dto/          Datos que entran y salen de la API (con sus validaciones)
├── security/     JWT: JwtService (genera y verifica), JwtFilter (lee el token en cada petición)
├── config/       SecurityConfig (reglas por rol, CORS), OpenApiConfig (Swagger), DatosIniciales
└── exception/    Errores de negocio y manejador global (respuestas 400/401/403/404/409)

src/main/resources/application.properties   Puerto, conexión a MySQL y configuración JWT
src/test/                                    39 pruebas (H2 en memoria, solo para las pruebas)
postman/                                     Colección de Postman de los 29 endpoints
```

## Cómo ejecutarlo

1. Tener MySQL 8 corriendo. La base `awsdcraft` y sus tablas se crean solas al arrancar.
2. Si MySQL no usa `root` / `root` en `localhost:3306`, definir las variables antes de arrancar:

   ```powershell
   $env:DB_URL = "jdbc:mysql://localhost:3306/awsdcraft?createDatabaseIfNotExist=true&serverTimezone=America/Santiago"
   $env:DB_USUARIO = "root"
   $env:DB_PASSWORD = "tu_password"
   ```

3. Arrancar el backend (puerto 8090):

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

Pruebas automatizadas: `.\mvnw.cmd test`.
Postman: **Import** → `postman/AWSDCraft-API.postman_collection.json` → **Run**.

## Usuarios de prueba

Los crea `DatosIniciales` la primera vez que arranca, junto con 5 categorías y 12 productos.

| Correo | Contraseña | Rol | Acceso |
| --- | --- | --- | --- |
| diegolobos@gmail.com | `Admin123` | ADMIN | Acceso total |
| camila.reyes@duoc.cl | `Vende123` | VENDEDOR | Lista y detalle de productos y de órdenes |
| javier.munoz@gmail.com | `Clien123` | CLIENTE | Solo la tienda |

## Modelo de datos

```
USUARIO 1──N BOLETA 1──N DETALLE_BOLETA N──1 PRODUCTO N──1 CATEGORIA
USUARIO 1──N REFRESH_TOKEN
```

## Endpoints (`/api/v1`)

| Recurso | Métodos | Acceso |
| --- | --- | --- |
| `/auth/login`, `/auth/registro`, `/auth/refresh`, `/auth/logout` | POST | Público |
| `/auth/perfil` | GET | Con sesión |
| `/productos`, `/productos/{id}` | GET | Público |
| `/productos`, `/productos/{id}` | POST, PUT, DELETE | ADMIN |
| `/productos/criticos` | GET | ADMIN |
| `/categorias`, `/categorias/{id}`, `/categorias/slug/{slug}` | GET | Público |
| `/categorias`, `/categorias/{id}` | POST, PUT, DELETE | ADMIN |
| `/boletas` | POST (comprar) | Público |
| `/boletas`, `/boletas/{id}` | GET | ADMIN, VENDEDOR (el cliente solo ve las suyas) |
| `/boletas/mis-boletas` | GET | Con sesión |
| `/boletas/{id}/estado`, `/boletas/{id}` | PATCH, DELETE | ADMIN |
| `/usuarios`, `/usuarios/{id}` | GET, POST, PUT, DELETE | ADMIN |
| `/reportes/resumen` | GET | ADMIN |

## Seguridad

- El login entrega un **access token JWT** (15 min), que se envía en `Authorization: Bearer <token>`, y un **refresh token** (7 días) guardado en la base de datos.
- `JwtFilter` verifica la firma y el vencimiento del token en cada petición; `/auth/refresh` entrega tokens nuevos y `/auth/logout` borra el refresh token.
- Permisos por rol en `SecurityConfig` (rutas) y `@PreAuthorize` (métodos). Contraseñas con BCrypt.
- En Swagger: hacer login, copiar el `accessToken` y pegarlo en **Authorize**.
