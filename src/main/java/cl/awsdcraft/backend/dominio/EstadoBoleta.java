package cl.awsdcraft.backend.dominio;

import java.util.List;

/**
 * Estados posibles de una boleta y las transiciones validas entre ellos.
 * El frontend replica estas mismas reglas en src/utilidades/estados.js.
 */
public enum EstadoBoleta {

    /** El pago fue aceptado y el stock ya se desconto. */
    PAGADA,

    /** El pedido salio a despacho. */
    ENVIADA,

    /** El medio de pago rechazo la compra: no se descuenta stock. */
    RECHAZADA,

    /** La compra se dejo sin efecto y el stock fue repuesto. */
    ANULADA;

    public List<EstadoBoleta> siguientes() {
        return switch (this) {
            case PAGADA -> List.of(ENVIADA, ANULADA);
            case ENVIADA -> List.of(ANULADA);
            case RECHAZADA, ANULADA -> List.of();
        };
    }

    public boolean puedeCambiarA(EstadoBoleta destino) {
        return siguientes().contains(destino);
    }

    /** Una boleta anulada o rechazada ya no afecta las ventas ni el inventario. */
    public boolean esFinal() {
        return siguientes().isEmpty();
    }
}
