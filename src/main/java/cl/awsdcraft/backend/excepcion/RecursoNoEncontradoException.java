package cl.awsdcraft.backend.excepcion;

/** Se lanza cuando el id o el codigo pedido no existe en la base de datos (HTTP 404). */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }

    public static RecursoNoEncontradoException de(String recurso, Object id) {
        return new RecursoNoEncontradoException("No se encontró " + recurso + " con identificador " + id + ".");
    }
}
