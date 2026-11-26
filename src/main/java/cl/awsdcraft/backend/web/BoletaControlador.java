package cl.awsdcraft.backend.web;

import cl.awsdcraft.backend.dominio.EstadoBoleta;
import cl.awsdcraft.backend.dto.BoletaDTO;
import cl.awsdcraft.backend.dto.BoletaRequest;
import cl.awsdcraft.backend.dto.CambioEstadoRequest;
import cl.awsdcraft.backend.seguridad.UsuarioDetalles;
import cl.awsdcraft.backend.servicio.BoletaServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Boletas de compra (ordenes).
 *
 * Reglas de acceso:
 *  - Comprar: abierto, tambien para invitados sin cuenta.
 *  - Listar todas y ver el detalle: ADMIN y VENDEDOR.
 *  - Cambiar el estado y eliminar: solo ADMIN.
 *  - Mis compras: cualquier usuario autenticado, limitado a las suyas.
 */
@RestController
@RequestMapping("/api/v1/boletas")
@Tag(name = "Boletas", description = "Ordenes de compra de la tienda")
public class BoletaControlador {

    private final BoletaServicio boletaServicio;

    public BoletaControlador(BoletaServicio boletaServicio) {
        this.boletaServicio = boletaServicio;
    }

    @PostMapping
    @Operation(summary = "Registrar una compra",
            description = "Recibe solo el id y la cantidad de cada producto. El backend toma el precio "
                    + "vigente de la base de datos, valida el stock, lo descuenta y numera la boleta. "
                    + "Funciona con o sin sesion iniciada.",
            security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Boleta registrada"),
            @ApiResponse(responseCode = "400", description = "Datos del checkout invalidos"),
            @ApiResponse(responseCode = "404", description = "Alguno de los productos no existe"),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente")
    })
    public ResponseEntity<BoletaDTO> crear(@Valid @RequestBody BoletaRequest peticion,
                                           @AuthenticationPrincipal UsuarioDetalles autenticado) {
        BoletaDTO boleta = boletaServicio.crear(
                peticion, autenticado == null ? null : autenticado.getUsuario());
        return ResponseEntity.status(HttpStatus.CREATED).body(boleta);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    @Operation(summary = "Listar todas las boletas",
            description = "Para el panel de administracion. Admite filtrar por estado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de boletas"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso")
    })
    public List<BoletaDTO> listar(
            @Parameter(description = "PAGADA, ENVIADA, RECHAZADA o ANULADA")
            @RequestParam(required = false) EstadoBoleta estado) {
        return boletaServicio.listar(estado);
    }

    @GetMapping("/mis-boletas")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Mis compras",
            description = "Boletas del usuario autenticado, incluidas las que hizo como invitado con su correo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de compras propias"),
            @ApiResponse(responseCode = "401", description = "Debes iniciar sesion")
    })
    public List<BoletaDTO> misBoletas(@AuthenticationPrincipal UsuarioDetalles autenticado) {
        return boletaServicio.listarDelUsuario(autenticado.getUsuario());
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener una boleta",
            description = "El administrador y el vendedor pueden ver cualquier boleta; "
                    + "un cliente solo las suyas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Boleta encontrada"),
            @ApiResponse(responseCode = "403", description = "La boleta pertenece a otro usuario"),
            @ApiResponse(responseCode = "404", description = "La boleta no existe")
    })
    public BoletaDTO obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetalles autenticado) {
        boolean esDelPanel = autenticado.getAuthorities().stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_ADMIN")
                        || autoridad.getAuthority().equals("ROLE_VENDEDOR"));

        if (!esDelPanel && !boletaServicio.perteneceA(id, autenticado.getUsuario())) {
            throw new AccessDeniedException("La boleta solicitada pertenece a otro usuario.");
        }

        return boletaServicio.obtener(id);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cambiar el estado de una boleta",
            description = "Transiciones permitidas: PAGADA a ENVIADA o ANULADA, y ENVIADA a ANULADA. "
                    + "Al anular se repone el stock descontado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso"),
            @ApiResponse(responseCode = "404", description = "La boleta no existe"),
            @ApiResponse(responseCode = "409", description = "La transicion de estado no esta permitida")
    })
    public BoletaDTO cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest peticion) {
        return boletaServicio.cambiarEstado(id, peticion.getEstado());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar una boleta",
            description = "Solo se admiten boletas rechazadas o anuladas, para no alterar las ventas.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Boleta eliminada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso"),
            @ApiResponse(responseCode = "404", description = "La boleta no existe"),
            @ApiResponse(responseCode = "409", description = "La boleta esta vigente y no se puede eliminar")
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        boletaServicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
