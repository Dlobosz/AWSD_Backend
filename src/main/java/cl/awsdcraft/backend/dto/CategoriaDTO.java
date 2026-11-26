package cl.awsdcraft.backend.dto;

import cl.awsdcraft.backend.dominio.Categoria;

/** Categoria tal como la recibe el frontend. */
public record CategoriaDTO(
        Long id,
        String nombre,
        String slug,
        String descripcion,
        String imagen,
        long cantidadProductos) {

    public static CategoriaDTO de(Categoria categoria, long cantidadProductos) {
        return new CategoriaDTO(
                categoria.getId(),
                categoria.getNombre(),
                categoria.getSlug(),
                categoria.getDescripcion(),
                categoria.getImagen(),
                cantidadProductos);
    }
}
