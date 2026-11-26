package cl.awsdcraft.backend.servicio;

import cl.awsdcraft.backend.dominio.EstadoBoleta;
import cl.awsdcraft.backend.dto.ResumenDTO;
import cl.awsdcraft.backend.repositorio.BoletaRepositorio;
import cl.awsdcraft.backend.repositorio.ProductoRepositorio;
import cl.awsdcraft.backend.repositorio.UsuarioRepositorio;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Indicadores de ventas e inventario para el dashboard y la pantalla de reportes.
 * Todos los calculos se hacen con consultas JPQL en la base de datos, no en memoria.
 */
@Service
@Transactional(readOnly = true)
public class ReporteServicio {

    /** Cuantos productos muestra el ranking de mas vendidos. */
    private static final int TOPE_RANKING = 5;

    private final BoletaRepositorio boletaRepositorio;
    private final ProductoRepositorio productoRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;

    public ReporteServicio(BoletaRepositorio boletaRepositorio,
                           ProductoRepositorio productoRepositorio,
                           UsuarioRepositorio usuarioRepositorio) {
        this.boletaRepositorio = boletaRepositorio;
        this.productoRepositorio = productoRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
    }

    public ResumenDTO generarResumen() {
        List<ResumenDTO.ProductoVendidoDTO> masVendidos = boletaRepositorio.rankingProductosVendidos().stream()
                .limit(TOPE_RANKING)
                .map(fila -> new ResumenDTO.ProductoVendidoDTO(
                        (String) fila[0], ((Number) fila[1]).longValue()))
                .toList();

        List<ResumenDTO.InventarioCategoriaDTO> inventario = productoRepositorio.resumirInventarioPorCategoria()
                .stream()
                .map(fila -> new ResumenDTO.InventarioCategoriaDTO(
                        (String) fila[0], ((Number) fila[1]).longValue(), ((Number) fila[2]).longValue()))
                .toList();

        return new ResumenDTO(
                boletaRepositorio.sumarTotalVendido(),
                boletaRepositorio.count(),
                boletaRepositorio.countByEstado(EstadoBoleta.PAGADA),
                boletaRepositorio.countByEstado(EstadoBoleta.ENVIADA),
                boletaRepositorio.countByEstado(EstadoBoleta.RECHAZADA),
                boletaRepositorio.countByEstado(EstadoBoleta.ANULADA),
                productoRepositorio.count(),
                productoRepositorio.sumarUnidadesEnInventario(),
                productoRepositorio.buscarEnStockCritico().size(),
                usuarioRepositorio.count(),
                masVendidos,
                inventario);
    }
}
