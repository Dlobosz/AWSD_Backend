package cl.awsdcraft.backend.repositorio;

import cl.awsdcraft.backend.dominio.Boleta;
import cl.awsdcraft.backend.dominio.EstadoBoleta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BoletaRepositorio extends JpaRepository<Boleta, Long> {

    List<Boleta> findAllByOrderByFechaDesc();

    List<Boleta> findByEstadoOrderByFechaDesc(EstadoBoleta estado);

    List<Boleta> findByUsuarioIdOrderByFechaDesc(Long usuarioId);

    List<Boleta> findByCorreoIgnoreCaseOrderByFechaDesc(String correo);

    long countByEstado(EstadoBoleta estado);

    /**
     * Indica si el producto aparece en alguna boleta, en cualquier estado. Se usa para no
     * borrar productos que forman parte del historial de ventas.
     */
    @Query("select count(d) > 0 from DetalleBoleta d where d.producto.id = :productoId")
    boolean existeDetalleConProducto(Long productoId);

    /** Total vendido: solo cuenta las boletas que siguen vigentes (pagadas o enviadas). */
    @Query("""
            select coalesce(sum(b.total), 0) from Boleta b
            where b.estado in (cl.awsdcraft.backend.dominio.EstadoBoleta.PAGADA,
                               cl.awsdcraft.backend.dominio.EstadoBoleta.ENVIADA)
            """)
    long sumarTotalVendido();

    /** Ranking de productos por unidades vendidas en boletas vigentes. */
    @Query("""
            select d.nombreProducto, sum(d.cantidad)
            from DetalleBoleta d join d.boleta b
            where b.estado in (cl.awsdcraft.backend.dominio.EstadoBoleta.PAGADA,
                               cl.awsdcraft.backend.dominio.EstadoBoleta.ENVIADA)
            group by d.nombreProducto
            order by sum(d.cantidad) desc
            """)
    List<Object[]> rankingProductosVendidos();
}
