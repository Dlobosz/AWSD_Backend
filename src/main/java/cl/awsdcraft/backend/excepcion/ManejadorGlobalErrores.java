package cl.awsdcraft.backend.excepcion;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Traduce las excepciones de toda la aplicacion a respuestas JSON con el mismo formato,
 * para que el frontend siempre sepa donde leer el mensaje de error.
 */
@RestControllerAdvice
public class ManejadorGlobalErrores {

    /** 400: fallo la validacion de los datos. Devuelve el detalle campo por campo. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validacion(MethodArgumentNotValidException ex, HttpServletRequest peticion) {
        Map<String, String> errores = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.badRequest().body(ErrorResponse.deCampos(
                HttpStatus.BAD_REQUEST.value(),
                "Datos invalidos",
                "Revisa los campos marcados.",
                peticion.getRequestURI(),
                errores));
    }

    /** 400: el cuerpo de la peticion no se pudo leer (JSON mal formado o enum desconocido). */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponse> peticionIlegible(Exception ex, HttpServletRequest peticion) {
        return ResponseEntity.badRequest().body(ErrorResponse.de(
                HttpStatus.BAD_REQUEST.value(),
                "Peticion invalida",
                "No se pudo interpretar la informacion enviada.",
                peticion.getRequestURI()));
    }

    /** 404: el recurso pedido no existe. */
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> noEncontrado(RecursoNoEncontradoException ex, HttpServletRequest peticion) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorResponse.de(
                HttpStatus.NOT_FOUND.value(),
                "No encontrado",
                ex.getMessage(),
                peticion.getRequestURI()));
    }

    /** 409: la peticion rompe una regla del negocio. */
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorResponse> reglaNegocio(ReglaNegocioException ex, HttpServletRequest peticion) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErrorResponse.de(
                HttpStatus.CONFLICT.value(),
                "Conflicto",
                ex.getMessage(),
                peticion.getRequestURI()));
    }

    /** 401: credenciales incorrectas o token invalido. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> noAutenticado(AuthenticationException ex, HttpServletRequest peticion) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ErrorResponse.de(
                HttpStatus.UNAUTHORIZED.value(),
                "No autenticado",
                "Correo o contrasena incorrectos.",
                peticion.getRequestURI()));
    }

    /** 403: el usuario esta autenticado pero su rol no tiene permiso. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> sinPermiso(AccessDeniedException ex, HttpServletRequest peticion) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ErrorResponse.de(
                HttpStatus.FORBIDDEN.value(),
                "Acceso denegado",
                "No tienes permisos para realizar esta accion.",
                peticion.getRequestURI()));
    }

    /** 500: cualquier error no previsto. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> errorInterno(Exception ex, HttpServletRequest peticion) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ErrorResponse.de(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Error interno",
                "Ocurrio un error inesperado en el servidor.",
                peticion.getRequestURI()));
    }
}
