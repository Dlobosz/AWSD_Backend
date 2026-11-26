package cl.awsdcraft.backend.servicio;

import cl.awsdcraft.backend.dominio.Categoria;
import cl.awsdcraft.backend.dominio.Producto;
import cl.awsdcraft.backend.dto.ProductoDTO;
import cl.awsdcraft.backend.dto.ProductoRequest;
import cl.awsdcraft.backend.excepcion.RecursoNoEncontradoException;
import cl.awsdcraft.backend.excepcion.ReglaNegocioException;
import cl.awsdcraft.backend.repositorio.BoletaRepositorio;
import cl.awsdcraft.backend.repositorio.ProductoRepositorio;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Logica de negocio del catalogo de productos. */
@Service
@Transactional
public class ProductoServicio {

    private final ProductoRepositorio productoRepositorio;
    private final CategoriaServicio categoriaServicio;
    private final BoletaRepositorio boletaRepositorio;

    public ProductoServicio(ProductoRepositorio productoRepositorio, CategoriaServicio categoriaServicio,
                            BoletaRepositorio boletaRepositorio) {
        this.productoRepositorio = productoRepositorio;
        this.categoriaServicio = categoriaServicio;
        this.boletaRepositorio = boletaRepositorio;
    }

    /**
     * Lista el catalogo aplicando los filtros opcionales que envia la tienda.
     * Si no se indica ninguno, devuelve todos los productos ordenados por nombre.
     */
    @Transactional(readOnly = true)
    public List<ProductoDTO> listar(String categoriaSlug, String texto, Boolean destacados, Boolean ofertas) {
        List<Producto> productos;

        if (texto != null && !texto.isBlank()) {
            productos = productoRepositorio.buscarPorTexto(texto.trim());
        } else if (categoriaSlug != null && !categoriaSlug.isBlank() && !"todas".equalsIgnoreCase(categoriaSlug)) {
            productos = productoRepositorio.findByCategoriaSlugOrderByNombreAsc(categoriaSlug);
        } else if (Boolean.TRUE.equals(destacados)) {
            productos = productoRepositorio.findByDestacadoTrueOrderByNombreAsc();
        } else if (Boolean.TRUE.equals(ofertas)) {
            productos = productoRepositorio.findByDescuentoGreaterThanOrderByDescuentoDesc(0);
        } else {
            productos = productoRepositorio.findAll(
                    org.springframework.data.domain.Sort.by("nombre").ascending());
        }

        return productos.stream().map(ProductoDTO::de).toList();
    }

    /** Productos cuyo stock llego al minimo: alerta de reposicion del panel de administracion. */
    @Transactional(readOnly = true)
    public List<ProductoDTO> listarCriticos() {
        return productoRepositorio.buscarEnStockCritico().stream().map(ProductoDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public ProductoDTO obtener(Long id) {
        return ProductoDTO.de(buscar(id));
    }

    public ProductoDTO crear(ProductoRequest peticion) {
        String codigo = peticion.getCodigo().trim().toUpperCase();

        if (productoRepositorio.existsByCodigo(codigo)) {
            throw new ReglaNegocioException("Ya existe un producto con el código " + codigo + ".");
        }

        Producto producto = new Producto();
        producto.setCodigo(codigo);
        copiarDatos(peticion, producto);

        return ProductoDTO.de(productoRepositorio.save(producto));
    }

    public ProductoDTO actualizar(Long id, ProductoRequest peticion) {
        Producto producto = buscar(id);
        String codigo = peticion.getCodigo().trim().toUpperCase();

        if (productoRepositorio.existsByCodigoAndIdNot(codigo, id)) {
            throw new ReglaNegocioException("Ya existe otro producto con el código " + codigo + ".");
        }

        producto.setCodigo(codigo);
        copiarDatos(peticion, producto);

        return ProductoDTO.de(producto);
    }

    /**
     * Elimina un producto que nunca se ha vendido. Si aparece en alguna boleta se rechaza,
     * porque el detalle de esa boleta lo referencia: para retirarlo de la venta basta con
     * dejar su stock en 0.
     */
    public void eliminar(Long id) {
        Producto producto = buscar(id);

        if (boletaRepositorio.existeDetalleConProducto(id)) {
            throw new ReglaNegocioException("No se puede eliminar " + producto.getNombre()
                    + " porque aparece en boletas registradas. Para dejar de venderlo, deja su stock en 0.");
        }

        productoRepositorio.delete(producto);
    }

    @Transactional(readOnly = true)
    public Producto buscar(Long id) {
        return productoRepositorio.findById(id)
                .orElseThrow(() -> RecursoNoEncontradoException.de("el producto", id));
    }

    private void copiarDatos(ProductoRequest peticion, Producto producto) {
        Categoria categoria = categoriaServicio.buscar(peticion.getCategoriaId());

        producto.setNombre(peticion.getNombre().trim());
        producto.setCategoria(categoria);
        producto.setPrecio(peticion.getPrecio());
        producto.setStock(peticion.getStock());
        producto.setStockCritico(peticion.getStockCritico());
        producto.setDescuento(peticion.getDescuento());
        producto.setTipoSwitch(peticion.getTipoSwitch());
        producto.setDescripcion(peticion.getDescripcion());
        producto.setImagen(peticion.getImagen());
        producto.setDestacado(peticion.getDestacado());
    }
}
