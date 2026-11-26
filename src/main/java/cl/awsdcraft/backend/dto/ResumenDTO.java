package cl.awsdcraft.backend.dto;

import java.util.List;

/** Indicadores del dashboard y del informe de reportes (solo ADMIN). */
public record ResumenDTO(
        long totalVendido,
        long totalBoletas,
        long boletasPagadas,
        long boletasEnviadas,
        long boletasRechazadas,
        long boletasAnuladas,
        long totalProductos,
        long unidadesInventario,
        long productosCriticos,
        long totalUsuarios,
        List<ProductoVendidoDTO> masVendidos,
        List<InventarioCategoriaDTO> inventarioPorCategoria) {

    /** Fila del ranking de productos mas vendidos. */
    public record ProductoVendidoDTO(String nombre, long unidades) {
    }

    /** Fila del inventario agrupado por categoria. */
    public record InventarioCategoriaDTO(String categoria, long productos, long unidades) {
    }
}
