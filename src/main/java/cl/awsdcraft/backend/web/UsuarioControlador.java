package cl.awsdcraft.backend.web;

import cl.awsdcraft.backend.dto.UsuarioDTO;
import cl.awsdcraft.backend.dto.UsuarioRequest;
import cl.awsdcraft.backend.servicio.UsuarioServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Mantenedor de usuarios. Todas las operaciones son exclusivas del administrador. */
@RestController
@RequestMapping("/api/v1/usuarios")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Usuarios", description = "Mantenedor de usuarios (solo administrador)")
public class UsuarioControlador {

    private final UsuarioServicio usuarioServicio;

    public UsuarioControlador(UsuarioServicio usuarioServicio) {
        this.usuarioServicio = usuarioServicio;
    }

    @GetMapping
    @Operation(summary = "Listar usuarios")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de usuarios"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso")
    })
    public List<UsuarioDTO> listar() {
        return usuarioServicio.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un usuario")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado"),
            @ApiResponse(responseCode = "404", description = "El usuario no existe")
    })
    public UsuarioDTO obtener(@PathVariable Long id) {
        return usuarioServicio.obtener(id);
    }

    @PostMapping
    @Operation(summary = "Crear un usuario",
            description = "Permite elegir el rol (ADMIN, VENDEDOR o CLIENTE). La contrasena se guarda cifrada.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario creado"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos"),
            @ApiResponse(responseCode = "409", description = "El RUN o el correo ya existen, o el RUN es invalido")
    })
    public ResponseEntity<UsuarioDTO> crear(@Valid @RequestBody UsuarioRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioServicio.crear(peticion));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un usuario",
            description = "Si la contrasena viene vacia se mantiene la que ya tenia.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario actualizado"),
            @ApiResponse(responseCode = "404", description = "El usuario no existe"),
            @ApiResponse(responseCode = "409", description = "Datos repetidos o quedaria el sistema sin administrador")
    })
    public UsuarioDTO actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest peticion) {
        return usuarioServicio.actualizar(id, peticion);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un usuario",
            description = "No se puede eliminar al unico administrador ni a un usuario con compras registradas.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Usuario eliminado"),
            @ApiResponse(responseCode = "404", description = "El usuario no existe"),
            @ApiResponse(responseCode = "409", description = "El usuario no se puede eliminar")
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        usuarioServicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
