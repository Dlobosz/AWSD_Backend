package cl.awsdcraft.backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Pruebas de integracion de la API: levantan la aplicacion completa sobre la base H2
 * en memoria (perfil test) y recorren los mismos caminos que usa el frontend.
 *
 * Verifican la integracion REST de punta a punta: autenticacion con JWT, restricciones
 * por rol, el flujo de compra y las validaciones de negocio.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("API REST de AWSDCraft")
class ApiRestIntegracionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper json;

    // ---------------------------------------------------------------- utilidades

    /** Inicia sesion y devuelve el access token listo para la cabecera Authorization. */
    private String token(String correo, String password) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo": "%s", "password": "%s"}
                                """.formatted(correo, password)))
                .andExpect(status().isOk())
                .andReturn();

        return json.readTree(resultado.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String tokenAdmin() throws Exception {
        return token("diegolobos@gmail.com", "Admin123");
    }

    private String tokenVendedor() throws Exception {
        return token("camila.reyes@duoc.cl", "Vende123");
    }

    private String tokenCliente() throws Exception {
        return token("javier.munoz@gmail.com", "Clien123");
    }

    // ---------------------------------------------------------------- catalogo publico

    @Test
    @DisplayName("el catalogo se puede leer sin iniciar sesion")
    void catalogoPublico() throws Exception {
        mockMvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()",
                        org.hamcrest.Matchers.greaterThanOrEqualTo(12)))
                .andExpect(jsonPath("$[0].precioFinal").exists());

        mockMvc.perform(get("/api/v1/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    @DisplayName("se puede filtrar el catalogo por categoria y buscar por texto")
    void filtrosDelCatalogo() throws Exception {
        mockMvc.perform(get("/api/v1/productos").param("categoria", "teclados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].categoria").value("teclados"));

        mockMvc.perform(get("/api/v1/productos").param("q", "keycaps"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre",
                        org.hamcrest.Matchers.containsStringIgnoringCase("keycaps")));
    }

    @Test
    @DisplayName("pedir un producto que no existe responde 404")
    void productoInexistente() throws Exception {
        mockMvc.perform(get("/api/v1/productos/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").exists());
    }

    // ---------------------------------------------------------------- autenticacion

    @Test
    @DisplayName("el login entrega tokens y los datos del usuario")
    void loginCorrecto() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo": "diegolobos@gmail.com", "password": "Admin123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.usuario.rol").value("ADMIN"))
                // La respuesta nunca debe incluir la contrasena.
                .andExpect(jsonPath("$.usuario.password").doesNotExist());
    }

    @Test
    @DisplayName("el login con contrasena incorrecta responde 401")
    void loginIncorrecto() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo": "diegolobos@gmail.com", "password": "equivocada"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos."));
    }

    @Test
    @DisplayName("un refresh token desconocido responde 401 con su propio mensaje")
    void refreshInvalido() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "no-existe"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("El refresh token no es válido."));
    }

    @Test
    @DisplayName("el perfil exige un token valido")
    void perfilProtegido() throws Exception {
        mockMvc.perform(get("/api/v1/auth/perfil"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/auth/perfil").header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("diegolobos@gmail.com"));

        mockMvc.perform(get("/api/v1/auth/perfil").header("Authorization", "Bearer token-falso"))
                .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- autorizacion por rol

    @Test
    @DisplayName("solo el administrador entra al mantenedor de usuarios")
    void usuariosSoloAdmin() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + tokenVendedor()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + tokenCliente()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].correo").value("diegolobos@gmail.com"));
    }

    @Test
    @DisplayName("el vendedor consulta ordenes pero no puede gestionar el catalogo")
    void permisosDelVendedor() throws Exception {
        String vendedor = "Bearer " + tokenVendedor();

        mockMvc.perform(get("/api/v1/boletas").header("Authorization", vendedor))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", vendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo": "X-99", "nombre": "No permitido", "categoriaId": 1,
                                 "precio": 1000, "stock": 1, "stockCritico": 1, "descripcion": "Descripción de prueba suficientemente larga"}
                                """))
                .andExpect(status().isForbidden());

        // Sin permiso recibe 403 de inmediato, aunque los datos vengan incompletos.
        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", vendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/categorias/1").header("Authorization", vendedor))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/reportes/resumen").header("Authorization", vendedor))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/productos/criticos").header("Authorization", vendedor))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("el cliente no puede ver el listado completo de ordenes")
    void permisosDelCliente() throws Exception {
        mockMvc.perform(get("/api/v1/boletas").header("Authorization", "Bearer " + tokenCliente()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/boletas/mis-boletas").header("Authorization", "Bearer " + tokenCliente()))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", "Bearer " + tokenCliente())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- flujo de compra

    @Test
    @DisplayName("una compra descuenta el stock, numera la boleta y calcula el total")
    void compraDescuentaStock() throws Exception {
        int stockInicial = stockDe(3);

        MvcResult compra = mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Javier", "apellidos": "Munoz Soto",
                                 "correo": "javier.munoz@gmail.com", "calle": "Pasaje Las Rosas 789",
                                 "region": "Region del Biobio", "comuna": "Concepcion",
                                 "metodoPago": "credito",
                                 "items": [{"productoId": 3, "cantidad": 2}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PAGADA"))
                .andExpect(jsonPath("$.codigo").value(org.hamcrest.Matchers.startsWith("BOL-")))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andReturn();

        JsonNode boleta = json.readTree(compra.getResponse().getContentAsString());
        int precioUnitario = boleta.get("items").get(0).get("precio").asInt();

        assertThat(boleta.get("total").asInt()).isEqualTo(precioUnitario * 2);
        assertThat(stockDe(3)).isEqualTo(stockInicial - 2);
    }

    @Test
    @DisplayName("el pago rechazado deja la boleta RECHAZADA y no toca el stock")
    void pagoRechazado() throws Exception {
        int stockInicial = stockDe(8);

        mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Javier", "apellidos": "Munoz",
                                 "correo": "javier.munoz@gmail.com", "calle": "Calle 1",
                                 "region": "Region del Biobio", "comuna": "Concepcion",
                                 "metodoPago": "rechazada",
                                 "items": [{"productoId": 8, "cantidad": 1}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("RECHAZADA"));

        assertThat(stockDe(8)).isEqualTo(stockInicial);
    }

    @Test
    @DisplayName("comprar mas unidades de las disponibles responde 409")
    void stockInsuficiente() throws Exception {
        mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Test", "apellidos": "Test", "correo": "test@gmail.com",
                                 "calle": "Calle 1", "region": "Region", "comuna": "Comuna",
                                 "metodoPago": "credito",
                                 "items": [{"productoId": 11, "cantidad": 999}]}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(
                        org.hamcrest.Matchers.containsString("Stock insuficiente")));
    }

    @Test
    @DisplayName("los datos del checkout se validan y se devuelve el error por campo")
    void validacionDelCheckout() throws Exception {
        mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "", "apellidos": "Perez", "correo": "alguien@hotmail.com",
                                 "calle": "Calle 1", "region": "Region", "comuna": "Comuna",
                                 "metodoPago": "credito",
                                 "items": [{"productoId": 1, "cantidad": 1}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.correo").exists());

        // Largos mínimos: nombre de 1 letra, correo corto, calle sin número y depto sin número.
        mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "A", "apellidos": "B", "correo": "ab@gmail.com",
                                 "calle": "Calle sin numero", "departamento": "a",
                                 "region": "Region", "comuna": "Comuna", "metodoPago": "credito",
                                 "items": [{"productoId": 1, "cantidad": 1}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.apellidos").exists())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.calle").exists())
                .andExpect(jsonPath("$.errores.departamento").exists());
    }

    @Test
    @DisplayName("un medio de pago desconocido se rechaza con 400 y no se registra la compra")
    void medioDePagoInvalido() throws Exception {
        int stockInicial = stockDe(10);

        mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Javier", "apellidos": "Munoz", "correo": "javier.munoz@gmail.com",
                                 "calle": "Calle 1", "region": "Region", "comuna": "Comuna",
                                 "metodoPago": "bitcoin",
                                 "items": [{"productoId": 10, "cantidad": 1}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.metodoPago").exists());

        assertThat(stockDe(10)).isEqualTo(stockInicial);
    }

    @Test
    @DisplayName("anular una boleta pagada repone el stock, y no se permite volver atras")
    void cicloDeEstados() throws Exception {
        String admin = "Bearer " + tokenAdmin();
        int stockInicial = stockDe(9);

        MvcResult compra = mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Javier", "apellidos": "Munoz",
                                 "correo": "javier.munoz@gmail.com", "calle": "Calle 1",
                                 "region": "Region", "comuna": "Comuna", "metodoPago": "credito",
                                 "items": [{"productoId": 9, "cantidad": 3}]}
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        long id = json.readTree(compra.getResponse().getContentAsString()).get("id").asLong();
        assertThat(stockDe(9)).isEqualTo(stockInicial - 3);

        mockMvc.perform(patch("/api/v1/boletas/" + id + "/estado")
                        .header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"estado": "ENVIADA"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENVIADA"));

        // ENVIADA no puede volver a PAGADA.
        mockMvc.perform(patch("/api/v1/boletas/" + id + "/estado")
                        .header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"estado": "PAGADA"}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/v1/boletas/" + id + "/estado")
                        .header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"estado": "ANULADA"}
                                """))
                .andExpect(status().isOk());

        assertThat(stockDe(9)).isEqualTo(stockInicial);
    }

    @Test
    @DisplayName("el vendedor no puede cambiar el estado de una boleta")
    void vendedorNoCambiaEstados() throws Exception {
        mockMvc.perform(patch("/api/v1/boletas/1/estado")
                        .header("Authorization", "Bearer " + tokenVendedor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"estado": "ENVIADA"}
                                """))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- mantenedor y reportes

    @Test
    @DisplayName("el administrador crea un producto y el codigo no se puede repetir")
    void crearProductoComoAdmin() throws Exception {
        String admin = "Bearer " + tokenAdmin();
        String cuerpo = """
                {"codigo": "TCL-900", "nombre": "Teclado de prueba", "categoriaId": 1,
                 "precio": 30000, "stock": 5, "stockCritico": 2, "descuento": 10,
                 "descripcion": "Producto creado por la prueba de integracion",
                 "imagen": "teclado-87.webp", "destacado": false}
                """;

        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("TCL-900"))
                .andExpect(jsonPath("$.precioFinal").value(27000));

        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("un descuento sobre 90 por ciento se rechaza con 400")
    void descuentoFueraDeRango() throws Exception {
        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", "Bearer " + tokenAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo": "TCL-901", "nombre": "Descuento invalido", "categoriaId": 1,
                                 "precio": 1000, "stock": 1, "stockCritico": 1, "descuento": 95,
                                 "descripcion": "Descripción de prueba suficientemente larga"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.descuento").exists());
    }

    @Test
    @DisplayName("no se puede registrar dos veces el mismo correo")
    void registroDuplicado() throws Exception {
        String cuerpo = """
                {"run": "171234565", "nombre": "Ana", "apellidos": "Soto",
                 "correo": "ana.soto@duoc.cl", "password": "Clave12",
                 "region": "Region Metropolitana de Santiago", "comuna": "Nunoa",
                 "direccion": "Calle Falsa 123"}
                """;

        mockMvc.perform(post("/api/v1/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.rol").value("CLIENTE"));

        mockMvc.perform(post("/api/v1/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("el registro con RUN invalido se rechaza")
    void registroConRunInvalido() throws Exception {
        mockMvc.perform(post("/api/v1/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"run": "190110229", "nombre": "Pedro", "apellidos": "Diaz",
                                 "correo": "pedro.diaz@gmail.com", "password": "Clave12",
                                 "region": "Region", "comuna": "Comuna", "direccion": "Calle 1"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(
                        org.hamcrest.Matchers.containsString("RUN")));
    }

    @Test
    @DisplayName("al editar un usuario con la contrasena vacia se mantiene la actual")
    void editarUsuarioSinCambiarContrasena() throws Exception {
        String admin = "Bearer " + tokenAdmin();
        String cuerpo = """
                {"run": "123456785", "nombre": "Clara", "apellidos": "Vidal", "correo": "clara.vidal@duoc.cl",
                 "password": "%s", "rol": "VENDEDOR", "region": "Region", "comuna": "Comuna", "direccion": "Calle 1"}
                """;
        MvcResult creado = mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo.formatted("Clave12")))
                .andExpect(status().isCreated())
                .andReturn();
        long id = json.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/v1/usuarios/" + id)
                        .header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo.formatted("")))
                .andExpect(status().isOk());

        token("clara.vidal@duoc.cl", "Clave12");

        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo.formatted("").replace("123456785", "111111111").replace("clara.vidal", "otra.persona")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(
                        org.hamcrest.Matchers.containsString("obligatoria")));
    }

    @Test
    @DisplayName("el resumen de reportes trae los indicadores del dashboard")
    void resumenDeReportes() throws Exception {
        mockMvc.perform(get("/api/v1/reportes/resumen").header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProductos").isNumber())
                .andExpect(jsonPath("$.unidadesInventario").isNumber())
                .andExpect(jsonPath("$.totalUsuarios").isNumber())
                .andExpect(jsonPath("$.inventarioPorCategoria").isArray())
                .andExpect(jsonPath("$.masVendidos").isArray());
    }

    @Test
    @DisplayName("no se puede borrar una categoria que tiene productos")
    void categoriaConProductos() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/v1/categorias/1")
                        .header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("no se puede borrar un producto que ya se vendio: responde 409 y el producto sigue")
    void productoConVentas() throws Exception {
        mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Javier", "apellidos": "Munoz", "correo": "javier.munoz@gmail.com",
                                 "calle": "Calle 1", "region": "Region", "comuna": "Comuna",
                                 "metodoPago": "debito",
                                 "items": [{"productoId": 5, "cantidad": 1}]}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/productos/5").header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(
                        org.hamcrest.Matchers.containsString("aparece en boletas registradas")));

        mockMvc.perform(get("/api/v1/productos/5")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("un producto que nunca se vendio se puede borrar")
    void productoSinVentas() throws Exception {
        String admin = "Bearer " + tokenAdmin();
        MvcResult creado = mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo": "TCL-902", "nombre": "Producto para borrar", "categoriaId": 1,
                                 "precio": 1000, "stock": 1, "stockCritico": 0, "descripcion": "Producto creado solo para probar el borrado"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long id = json.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/v1/productos/" + id).header("Authorization", admin))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/productos/" + id)).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- errores de la API

    @Test
    @DisplayName("una ruta que no existe responde 404 con el formato de error de la API")
    void rutaInexistente() throws Exception {
        mockMvc.perform(get("/api/v1/no-existe").header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404))
                .andExpect(jsonPath("$.ruta").value("/api/v1/no-existe"));
    }

    @Test
    @DisplayName("un metodo HTTP no soportado responde 405 e informa los metodos permitidos")
    void metodoNoPermitido() throws Exception {
        mockMvc.perform(put("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.estado").value(405))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .header().string("Allow", org.hamcrest.Matchers.containsString("POST")));
    }

    @Test
    @DisplayName("un id que no es numero responde 400 y no 500")
    void idNoNumerico() throws Exception {
        mockMvc.perform(get("/api/v1/productos/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));
    }

    /** Lee el stock actual de un producto desde la propia API. */
    private int stockDe(long productoId) throws Exception {
        MvcResult resultado = mockMvc.perform(get("/api/v1/productos/" + productoId))
                .andExpect(status().isOk())
                .andReturn();
        return json.readTree(resultado.getResponse().getContentAsString()).get("stock").asInt();
    }
}
