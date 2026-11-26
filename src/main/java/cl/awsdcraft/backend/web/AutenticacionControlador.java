package cl.awsdcraft.backend.web;

import cl.awsdcraft.backend.dto.AuthResponse;
import cl.awsdcraft.backend.dto.LoginRequest;
import cl.awsdcraft.backend.dto.RegistroRequest;
import cl.awsdcraft.backend.dto.TokenRequest;
import cl.awsdcraft.backend.dto.UsuarioDTO;
import cl.awsdcraft.backend.seguridad.UsuarioDetalles;
import cl.awsdcraft.backend.servicio.AutenticacionServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de autenticacion: inicio de sesion, registro, renovacion y cierre de sesion. */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión, registro y manejo de tokens JWT")
public class AutenticacionControlador {

    private final AutenticacionServicio autenticacionServicio;

    public AutenticacionControlador(AutenticacionServicio autenticacionServicio) {
        this.autenticacionServicio = autenticacionServicio;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión",
            description = "Valida el correo y la contraseña y devuelve el access token, el refresh token "
                    + "y los datos del usuario.",
            security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Credenciales correctas"),
            @ApiResponse(responseCode = "400", description = "Faltan datos obligatorios"),
            @ApiResponse(responseCode = "401", description = "Correo o contraseña incorrectos")
    })
    public AuthResponse login(@Valid @RequestBody LoginRequest peticion) {
        return autenticacionServicio.login(peticion);
    }

    @PostMapping("/registro")
    @Operation(summary = "Registrar un cliente",
            description = "Crea una cuenta nueva con rol CLIENTE y devuelve la sesión ya iniciada.",
            security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cuenta creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "409", description = "El RUN o el correo ya estan registrados")
    })
    public ResponseEntity<AuthResponse> registrar(@Valid @RequestBody RegistroRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(autenticacionServicio.registrar(peticion));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar el access token",
            description = "Entrega un nuevo par de tokens a partir de un refresh token vigente.",
            security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tokens renovados"),
            @ApiResponse(responseCode = "401", description = "Refresh token inválido o expirado")
    })
    public AuthResponse refrescar(@Valid @RequestBody TokenRequest peticion) {
        return autenticacionServicio.refrescar(peticion.getRefreshToken());
    }

    @PostMapping("/logout")
    @Operation(summary = "Cerrar sesión",
            description = "Revoca el refresh token para que no se pueda volver a usar.",
            security = {})
    @ApiResponse(responseCode = "204", description = "Sesión cerrada")
    public ResponseEntity<Void> logout(@Valid @RequestBody TokenRequest peticion) {
        autenticacionServicio.logout(peticion.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/perfil")
    @Operation(summary = "Perfil del usuario autenticado",
            description = "Devuelve los datos del usuario dueño del token. El frontend lo usa para "
                    + "revalidar la sesión al recargar la página.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Datos del usuario"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido o expirado")
    })
    public UsuarioDTO perfil(@AuthenticationPrincipal UsuarioDetalles autenticado) {
        return autenticacionServicio.perfil(autenticado.getUsuario());
    }
}
