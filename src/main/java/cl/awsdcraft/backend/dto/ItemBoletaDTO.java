package cl.awsdcraft.backend.dto;

import cl.awsdcraft.backend.dominio.DetalleBoleta;

/**
 * Linea de la boleta. Usa los mismos nombres de campo que el carrito del frontend
 * (id, nombre, precio, cantidad, imagen) para que la tabla se dibuje sin conversiones.
 */
public record ItemBoletaDTO(
        Long id,
        Long productoId,
        String nombre,
        String imagen,
        Integer precio,
        Integer cantidad,
        Integer subtotal) {

    public static ItemBoletaDTO de(DetalleBoleta detalle) {
        return new ItemBoletaDTO(
                detalle.getId(),
                detalle.getProducto() == null ? null : detalle.getProducto().getId(),
                detalle.getNombreProducto(),
                detalle.getImagen(),
                detalle.getPrecioUnitario(),
                detalle.getCantidad(),
                detalle.subtotal());
    }
}
