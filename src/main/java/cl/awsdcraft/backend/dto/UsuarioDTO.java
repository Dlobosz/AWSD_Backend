package cl.awsdcraft.backend.dto;

import cl.awsdcraft.backend.dominio.Usuario;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Usuario tal como lo devuelve la API. Nunca incluye la contrasena. */
public record UsuarioDTO(
        Long id,
        String run,
        String nombre,
        String apellidos,
        String correo,
        LocalDate fechaNacimiento,
        String rol,
        String rolEtiqueta,
        String region,
        String comuna,
        String direccion,
        LocalDateTime fechaRegistro) {

    public static UsuarioDTO de(Usuario usuario) {
        return new UsuarioDTO(
                usuario.getId(),
                usuario.getRun(),
                usuario.getNombre(),
                usuario.getApellidos(),
                usuario.getCorreo(),
                usuario.getFechaNacimiento(),
                usuario.getRol().name(),
                usuario.getRol().getEtiqueta(),
                usuario.getRegion(),
                usuario.getComuna(),
                usuario.getDireccion(),
                usuario.getFechaRegistro());
    }
}
