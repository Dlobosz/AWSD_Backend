package cl.awsdcraft.backend.repositorio;

import cl.awsdcraft.backend.dominio.Producto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductoRepositorio extends JpaRepository<Producto, Long> {

    Optional<Producto> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    List<Producto> findByCategoriaSlugOrderByNombreAsc(String slug);

    List<Producto> findByDestacadoTrueOrderByNombreAsc();

    List<Producto> findByDescuentoGreaterThanOrderByDescuentoDesc(int descuento);

    boolean existsByCategoriaId(Long categoriaId);

    /** Productos cuyo stock llego al minimo definido (alerta de reposicion). */
    @Query("select p from Producto p where p.stock <= p.stockCritico order by p.stock asc")
    List<Producto> buscarEnStockCritico();

    @Query("""
            select p from Producto p
            where lower(p.nombre) like lower(concat('%', :texto, '%'))
               or lower(p.codigo) like lower(concat('%', :texto, '%'))
            order by p.nombre asc
            """)
    List<Producto> buscarPorTexto(String texto);

    @Query("select coalesce(sum(p.stock), 0) from Producto p")
    long sumarUnidadesEnInventario();

    /** Cantidad de productos y de unidades agrupadas por categoria (reporte de inventario). */
    @Query("""
            select c.nombre, count(p), coalesce(sum(p.stock), 0)
            from Producto p join p.categoria c
            group by c.nombre
            order by c.nombre asc
            """)
    List<Object[]> resumirInventarioPorCategoria();

    long countByCategoriaId(Long categoriaId);
}
