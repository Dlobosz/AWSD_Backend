package cl.awsdcraft.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Linea del carrito que envia el frontend al pagar. Solo viajan el id del producto y la
 * cantidad: el precio lo toma el backend de la base de datos para que no se pueda alterar.
 */
public class ItemOrdenRequest {

    @NotNull(message = "Falta el producto.")
    private Long productoId;

    @NotNull(message = "Falta la cantidad.")
    @Min(value = 1, message = "La cantidad debe ser al menos 1.")
    private Integer cantidad;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }
}
