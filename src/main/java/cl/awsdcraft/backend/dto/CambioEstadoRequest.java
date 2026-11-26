package cl.awsdcraft.backend.dto;

import cl.awsdcraft.backend.dominio.EstadoBoleta;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de PATCH /boletas/{id}/estado. */
public class CambioEstadoRequest {

    @NotNull(message = "Indica el nuevo estado.")
    private EstadoBoleta estado;

    public EstadoBoleta getEstado() {
        return estado;
    }

    public void setEstado(EstadoBoleta estado) {
        this.estado = estado;
    }
}
