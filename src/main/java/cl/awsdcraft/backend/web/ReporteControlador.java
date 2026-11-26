package cl.awsdcraft.backend.web;

import cl.awsdcraft.backend.dto.ResumenDTO;
import cl.awsdcraft.backend.servicio.ReporteServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Informes de ventas e inventario para el panel de administracion. */
@RestController
@RequestMapping("/api/v1/reportes")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Reportes", description = "Indicadores de ventas e inventario (solo administrador)")
public class ReporteControlador {

    private final ReporteServicio reporteServicio;

    public ReporteControlador(ReporteServicio reporteServicio) {
        this.reporteServicio = reporteServicio;
    }

    @GetMapping("/resumen")
    @Operation(summary = "Resumen general",
            description = "Total vendido, boletas por estado, inventario por categoría, productos más "
                    + "vendidos, stock crítico y cantidad de usuarios. Alimenta el dashboard y la "
                    + "pantalla de reportes.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resumen generado"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso")
    })
    public ResumenDTO resumen() {
        return reporteServicio.generarResumen();
    }
}
