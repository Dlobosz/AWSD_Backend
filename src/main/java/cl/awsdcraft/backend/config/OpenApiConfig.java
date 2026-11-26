package cl.awsdcraft.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentacion de la API con OpenAPI 3 (Swagger UI).
 *
 * Al declarar el esquema "bearerAuth", Swagger UI muestra el boton "Authorize", donde se pega
 * el access token obtenido en /auth/login para poder probar los endpoints protegidos.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI apiAwsdcraft() {
        final String esquema = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("API REST AWSDCraft.cl")
                        .version("1.0.0")
                        .description("""
                                API de la tienda de teclados mecanicos AWSDCraft.cl.

                                Gestiona el catalogo (categorias y productos), los usuarios, las boletas de
                                compra y los reportes de ventas e inventario.

                                Autenticacion: obten un token en POST /api/v1/auth/login y presiona
                                "Authorize" para enviarlo en la cabecera Authorization de cada peticion.

                                Roles: ADMIN (acceso total), VENDEDOR (consulta de productos y ordenes)
                                y CLIENTE (tienda y sus propias compras).
                                """)
                        .contact(new Contact()
                                .name("Equipo AWSDCraft - DSY1104 Desarrollo Fullstack II")
                                .url("https://github.com/Dlobosz/AWSD_Backend"))
                        .license(new License().name("Uso academico - Duoc UC")))
                .servers(List.of(new Server().url("/").description("Servidor actual")))
                .addSecurityItem(new SecurityRequirement().addList(esquema))
                .components(new Components().addSecuritySchemes(esquema, new SecurityScheme()
                        .name(esquema)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Pega aqui el accessToken devuelto por /api/v1/auth/login")));
    }
}
