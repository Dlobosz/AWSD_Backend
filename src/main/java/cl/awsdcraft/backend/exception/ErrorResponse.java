package cl.awsdcraft.backend.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Formato unico de error de la API. El frontend lee "mensaje" para el aviso general
 * y "errores" para marcar en rojo cada campo del formulario.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        LocalDateTime instante,
        int estado,
        String error,
        String mensaje,
        String ruta,
        Map<String, String> errores) {

    public static ErrorResponse de(int estado, String error, String mensaje, String ruta) {
        return new ErrorResponse(LocalDateTime.now(), estado, error, mensaje, ruta, null);
    }

    public static ErrorResponse deCampos(int estado, String error, String mensaje, String ruta,
                                         Map<String, String> errores) {
        return new ErrorResponse(LocalDateTime.now(), estado, error, mensaje, ruta, errores);
    }
}
