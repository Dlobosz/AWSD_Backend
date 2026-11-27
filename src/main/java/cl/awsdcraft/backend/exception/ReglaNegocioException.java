package cl.awsdcraft.backend.exception;

/**
 * Se lanza cuando la peticion es valida en su formato pero rompe una regla del negocio
 * (por ejemplo: stock insuficiente, correo repetido o un cambio de estado no permitido).
 * Se traduce a HTTP 409 Conflict.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
