package cl.awsdcraft.backend.service;

import cl.awsdcraft.backend.model.EstadoBoleta;
import cl.awsdcraft.backend.dto.ResumenDTO;
import cl.awsdcraft.backend.repository.BoletaRepository;
import cl.awsdcraft.backend.repository.ProductoRepository;
import cl.awsdcraft.backend.repository.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Indicadores de ventas e inventario para el dashboard y la pantalla de reportes.
 * Todos los calculos se hacen con consultas JPQL en la base de datos, no en memoria.
 */
@Service
@Transactional(readOnly = true)
public class ReporteService {

    /** Cuantos productos muestra el ranking de mas vendidos. */
    private static final int TOPE_RANKING = 5;

    private final BoletaRepository boletaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public ReporteService(BoletaRepository boletaRepository,
                           ProductoRepository productoRepository,
                           UsuarioRepository usuarioRepository) {
        this.boletaRepository = boletaRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public ResumenDTO generarResumen() {
        List<ResumenDTO.ProductoVendidoDTO> masVendidos = boletaRepository.rankingProductosVendidos().stream()
                .limit(TOPE_RANKING)
                .map(fila -> new ResumenDTO.ProductoVendidoDTO(
                        (String) fila[0], ((Number) fila[1]).longValue()))
                .toList();

        List<ResumenDTO.InventarioCategoriaDTO> inventario = productoRepository.resumirInventarioPorCategoria()
                .stream()
                .map(fila -> new ResumenDTO.InventarioCategoriaDTO(
                        (String) fila[0], ((Number) fila[1]).longValue(), ((Number) fila[2]).longValue()))
                .toList();

        return new ResumenDTO(
                boletaRepository.sumarTotalVendido(),
                boletaRepository.count(),
                boletaRepository.countByEstado(EstadoBoleta.PAGADA),
                boletaRepository.countByEstado(EstadoBoleta.ENVIADA),
                boletaRepository.countByEstado(EstadoBoleta.RECHAZADA),
                boletaRepository.countByEstado(EstadoBoleta.ANULADA),
                productoRepository.count(),
                productoRepository.sumarUnidadesEnInventario(),
                productoRepository.buscarEnStockCritico().size(),
                usuarioRepository.count(),
                masVendidos,
                inventario);
    }
}
