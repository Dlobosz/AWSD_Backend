package cl.awsdcraft.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Datos que se envian al crear o actualizar un producto. */
public class ProductoRequest {

    @NotBlank(message = "Ingresa el código del producto.")
    @Size(min = 3, max = 20, message = "El código debe tener entre 3 y 20 caracteres.")
    private String codigo;

    @NotBlank(message = "Ingresa el nombre.")
    @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres.")
    private String nombre;

    @NotNull(message = "Selecciona una categoría.")
    private Long categoriaId;

    @NotNull(message = "Ingresa el precio.")
    @Min(value = 1, message = "El precio debe ser mayor a 0.")
    private Integer precio;

    @NotNull(message = "Ingresa el stock.")
    @Min(value = 0, message = "El stock no puede ser negativo.")
    private Integer stock;

    @NotNull(message = "Ingresa el stock crítico.")
    @Min(value = 0, message = "El stock crítico no puede ser negativo.")
    private Integer stockCritico;

    @Min(value = 0, message = "El descuento no puede ser negativo.")
    @Max(value = 90, message = "El descuento no puede superar el 90 por ciento.")
    private Integer descuento = 0;

    @Size(max = 60, message = "El tipo de switch no puede superar los 60 caracteres.")
    private String tipoSwitch;

    @NotBlank(message = "Ingresa una descripción.")
    @Size(min = 10, max = 500, message = "La descripción debe tener entre 10 y 500 caracteres.")
    private String descripcion;

    @Size(max = 120, message = "El nombre de la imagen no puede superar los 120 caracteres.")
    private String imagen;

    private Boolean destacado = false;

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
    }

    public Integer getPrecio() {
        return precio;
    }

    public void setPrecio(Integer precio) {
        this.precio = precio;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Integer getStockCritico() {
        return stockCritico;
    }

    public void setStockCritico(Integer stockCritico) {
        this.stockCritico = stockCritico;
    }

    public Integer getDescuento() {
        return descuento;
    }

    public void setDescuento(Integer descuento) {
        this.descuento = descuento;
    }

    public String getTipoSwitch() {
        return tipoSwitch;
    }

    public void setTipoSwitch(String tipoSwitch) {
        this.tipoSwitch = tipoSwitch;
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

    public Boolean getDestacado() {
        return destacado;
    }

    public void setDestacado(Boolean destacado) {
        this.destacado = destacado;
    }
}
