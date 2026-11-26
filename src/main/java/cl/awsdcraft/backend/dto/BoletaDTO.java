package cl.awsdcraft.backend.dto;

import cl.awsdcraft.backend.dominio.Boleta;
import java.time.LocalDateTime;
import java.util.List;

/** Boleta completa tal como la muestra el frontend (detalle, listado y "Mis compras"). */
public record BoletaDTO(
        Long id,
        String codigo,
        LocalDateTime fecha,
        String estado,
        Long usuarioId,
        String nombre,
        String apellidos,
        String correo,
        String calle,
        String departamento,
        String region,
        String comuna,
        String indicaciones,
        String metodoPago,
        Integer total,
        List<ItemBoletaDTO> items) {

    public static BoletaDTO de(Boleta boleta) {
        return new BoletaDTO(
                boleta.getId(),
                boleta.getCodigo(),
                boleta.getFecha(),
                boleta.getEstado().name(),
                boleta.getUsuario() == null ? null : boleta.getUsuario().getId(),
                boleta.getNombre(),
                boleta.getApellidos(),
                boleta.getCorreo(),
                boleta.getCalle(),
                boleta.getDepartamento(),
                boleta.getRegion(),
                boleta.getComuna(),
                boleta.getIndicaciones(),
                boleta.getMetodoPago(),
                boleta.getTotal(),
                boleta.getDetalles().stream().map(ItemBoletaDTO::de).toList());
    }
}
