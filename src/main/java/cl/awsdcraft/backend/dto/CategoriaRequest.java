package cl.awsdcraft.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos que se envian al crear o actualizar una categoria. */
public class CategoriaRequest {

    @NotBlank(message = "Ingresa el nombre de la categoría.")
    @Size(min = 3, max = 60, message = "El nombre debe tener entre 3 y 60 caracteres.")
    private String nombre;

    @Pattern(regexp = "^[a-z0-9-]*$", message = "El slug solo admite minúsculas, números y guiones.")
    @Size(max = 60, message = "El slug no puede superar los 60 caracteres.")
    private String slug;

    @Size(min = 10, max = 300, message = "La descripción debe tener entre 10 y 300 caracteres.")
    private String descripcion;

    @Size(max = 120, message = "El nombre de la imagen no puede superar los 120 caracteres.")
    private String imagen;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }
}
