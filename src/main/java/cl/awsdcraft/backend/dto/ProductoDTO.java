package cl.awsdcraft.backend.dto;

import cl.awsdcraft.backend.dominio.Producto;

/**
 * Producto tal como lo consume el frontend. Incluye dos valores calculados por el backend:
 * precioFinal (precio con el descuento aplicado) y critico (stock bajo el minimo).
 */
public record ProductoDTO(
        Long id,
        String codigo,
        String nombre,
        Long categoriaId,
        String categoria,
        String categoriaNombre,
        Integer precio,
        Integer precioFinal,
        Integer descuento,
        Integer stock,
        Integer stockCritico,
        Boolean critico,
        String tipoSwitch,
        String descripcion,
        String imagen,
        Boolean destacado) {

    public static ProductoDTO de(Producto producto) {
        return new ProductoDTO(
                producto.getId(),
                producto.getCodigo(),
                producto.getNombre(),
                producto.getCategoria().getId(),
                producto.getCategoria().getSlug(),
                producto.getCategoria().getNombre(),
                producto.getPrecio(),
                producto.precioFinal(),
                producto.getDescuento(),
                producto.getStock(),
                producto.getStockCritico(),
                producto.enStockCritico(),
                producto.getTipoSwitch(),
                producto.getDescripcion(),
                producto.getImagen(),
                producto.getDestacado());
    }
}
