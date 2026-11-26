package cl.awsdcraft.backend.excepcion;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Traduce las excepciones de toda la aplicación a respuestas JSON con el mismo formato,
 * para que el frontend siempre sepa dónde leer el mensaje de error.
 *
 * Cada error conocido tiene su propio código HTTP (400, 401, 403, 404, 405, 409, 415).
 * Solo lo realmente inesperado termina en 500, y en ese caso se registra en el log del
 * servidor con su detalle para poder diagnosticarlo.
 */
@RestControllerAdvice
public class ManejadorGlobalErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorGlobalErrores.class);

    /** 400: falló la validación de los datos. Devuelve el detalle campo por campo. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validacion(MethodArgumentNotValidException ex, HttpServletRequest peticion) {
        Map<String, String> errores = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.badRequest().body(ErrorResponse.deCampos(
                HttpStatus.BAD_REQUEST.value(),
                "Datos inválidos",
                "Revisa los campos marcados.",
                peticion.getRequestURI(),
                errores));
    }

    /** 400: el cuerpo o un parámetro no se pudo interpretar (JSON mal formado, enum o id inválido). */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponse> peticionIlegible(Exception ex, HttpServletRequest peticion) {
        return ResponseEntity.badRequest().body(ErrorResponse.de(
                HttpStatus.BAD_REQUEST.value(),
                "Petición inválida",
                "No se pudo interpretar la información enviada.",
                peticion.getRequestURI()));
    }

    /** 400: falta un parámetro obligatorio de la URL. */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> parametroFaltante(MissingServletRequestParameterException ex,
                                                           HttpServletRequest peticion) {
        return ResponseEntity.badRequest().body(ErrorResponse.de(
                HttpStatus.BAD_REQUEST.value(),
                "Petición inválida",
                "Falta el parámetro obligatorio " + ex.getParameterName() + ".",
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

    /** 404: la ruta no corresponde a ningún endpoint de la API. */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> rutaInexistente(NoResourceFoundException ex, HttpServletRequest peticion) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorResponse.de(
                HttpStatus.NOT_FOUND.value(),
                "No encontrado",
                "La ruta solicitada no existe en la API.",
                peticion.getRequestURI()));
    }

    /** 405: la ruta existe, pero no acepta el método HTTP usado (por ejemplo PUT en vez de POST). */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> metodoNoPermitido(HttpRequestMethodNotSupportedException ex,
                                                           HttpServletRequest peticion) {
        ResponseEntity.BodyBuilder respuesta = ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED);
        if (ex.getSupportedHttpMethods() != null) {
            respuesta.allow(ex.getSupportedHttpMethods().toArray(HttpMethod[]::new));
        }
        return respuesta.body(ErrorResponse.de(
                HttpStatus.METHOD_NOT_ALLOWED.value(),
                "Método no permitido",
                "El método " + ex.getMethod() + " no está permitido en esta ruta.",
                peticion.getRequestURI()));
    }

    /** 415: el cuerpo no viene como JSON. */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> formatoNoSoportado(HttpMediaTypeNotSupportedException ex,
                                                            HttpServletRequest peticion) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(ErrorResponse.de(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
                "Formato no soportado",
                "El cuerpo de la petición debe enviarse como JSON (Content-Type: application/json).",
                peticion.getRequestURI()));
    }

    /** 409: la petición rompe una regla del negocio. */
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorResponse> reglaNegocio(ReglaNegocioException ex, HttpServletRequest peticion) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErrorResponse.de(
                HttpStatus.CONFLICT.value(),
                "Conflicto",
                ex.getMessage(),
                peticion.getRequestURI()));
    }

    /**
     * 409: la base de datos rechazó la operación por una restricción (llave foránea o dato único).
     * Los servicios validan estas reglas antes; esto es una red de seguridad para que nunca
     * llegue un 500 al usuario por este motivo.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> integridad(DataIntegrityViolationException ex, HttpServletRequest peticion) {
        log.warn("Restricción de la base de datos en {}: {}", peticion.getRequestURI(),
                ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErrorResponse.de(
                HttpStatus.CONFLICT.value(),
                "Conflicto",
                "La operación no se puede completar porque el registro está relacionado con otros datos.",
                peticion.getRequestURI()));
    }

    /**
     * 401: credenciales incorrectas o refresh token inválido. Los mensajes de BadCredentialsException
     * los escribe el propio servicio de autenticación, por eso se pueden mostrar tal cual.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> noAutenticado(AuthenticationException ex, HttpServletRequest peticion) {
        String mensaje = ex instanceof BadCredentialsException && ex.getMessage() != null
                ? ex.getMessage()
                : "Debes iniciar sesión para acceder a este recurso.";
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ErrorResponse.de(
                HttpStatus.UNAUTHORIZED.value(),
                "No autenticado",
                mensaje,
                peticion.getRequestURI()));
    }

    /** 403: el usuario está autenticado, pero su rol no tiene permiso. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> sinPermiso(AccessDeniedException ex, HttpServletRequest peticion) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ErrorResponse.de(
                HttpStatus.FORBIDDEN.value(),
                "Acceso denegado",
                "No tienes permisos para realizar esta acción.",
                peticion.getRequestURI()));
    }

    /** 500: cualquier error no previsto. Se registra completo en el log del servidor. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> errorInterno(Exception ex, HttpServletRequest peticion) {
        log.error("Error no controlado en {} {}", peticion.getMethod(), peticion.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ErrorResponse.de(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Error interno",
                "Ocurrió un error inesperado en el servidor.",
                peticion.getRequestURI()));
    }
}
