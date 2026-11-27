package cl.awsdcraft.backend.service;

import cl.awsdcraft.backend.model.Categoria;
import cl.awsdcraft.backend.model.Producto;
import cl.awsdcraft.backend.dto.ProductoDTO;
import cl.awsdcraft.backend.dto.ProductoRequest;
import cl.awsdcraft.backend.exception.RecursoNoEncontradoException;
import cl.awsdcraft.backend.exception.ReglaNegocioException;
import cl.awsdcraft.backend.repository.BoletaRepository;
import cl.awsdcraft.backend.repository.ProductoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Logica de negocio del catalogo de productos. */
@Service
@Transactional
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaService categoriaService;
    private final BoletaRepository boletaRepository;

    public ProductoService(ProductoRepository productoRepository, CategoriaService categoriaService,
                            BoletaRepository boletaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaService = categoriaService;
        this.boletaRepository = boletaRepository;
    }

    /**
     * Lista el catalogo aplicando los filtros opcionales que envia la tienda.
     * Si no se indica ninguno, devuelve todos los productos ordenados por nombre.
     */
    @Transactional(readOnly = true)
    public List<ProductoDTO> listar(String categoriaSlug, String texto, Boolean destacados, Boolean ofertas) {
        List<Producto> productos;

        if (texto != null && !texto.isBlank()) {
            productos = productoRepository.buscarPorTexto(texto.trim());
        } else if (categoriaSlug != null && !categoriaSlug.isBlank() && !"todas".equalsIgnoreCase(categoriaSlug)) {
            productos = productoRepository.findByCategoriaSlugOrderByNombreAsc(categoriaSlug);
        } else if (Boolean.TRUE.equals(destacados)) {
            productos = productoRepository.findByDestacadoTrueOrderByNombreAsc();
        } else if (Boolean.TRUE.equals(ofertas)) {
            productos = productoRepository.findByDescuentoGreaterThanOrderByDescuentoDesc(0);
        } else {
            productos = productoRepository.findAll(
                    org.springframework.data.domain.Sort.by("nombre").ascending());
        }

        return productos.stream().map(ProductoDTO::de).toList();
    }

    /** Productos cuyo stock llego al minimo: alerta de reposicion del panel de administracion. */
    @Transactional(readOnly = true)
    public List<ProductoDTO> listarCriticos() {
        return productoRepository.buscarEnStockCritico().stream().map(ProductoDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public ProductoDTO obtener(Long id) {
        return ProductoDTO.de(buscar(id));
    }

    public ProductoDTO crear(ProductoRequest peticion) {
        String codigo = peticion.getCodigo().trim().toUpperCase();

        if (productoRepository.existsByCodigo(codigo)) {
            throw new ReglaNegocioException("Ya existe un producto con el código " + codigo + ".");
        }

        Producto producto = new Producto();
        producto.setCodigo(codigo);
        copiarDatos(peticion, producto);

        return ProductoDTO.de(productoRepository.save(producto));
    }

    public ProductoDTO actualizar(Long id, ProductoRequest peticion) {
        Producto producto = buscar(id);
        String codigo = peticion.getCodigo().trim().toUpperCase();

        if (productoRepository.existsByCodigoAndIdNot(codigo, id)) {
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

        if (boletaRepository.existeDetalleConProducto(id)) {
            throw new ReglaNegocioException("No se puede eliminar " + producto.getNombre()
                    + " porque aparece en boletas registradas. Para dejar de venderlo, deja su stock en 0.");
        }

        productoRepository.delete(producto);
    }

    @Transactional(readOnly = true)
    public Producto buscar(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> RecursoNoEncontradoException.de("el producto", id));
    }

    private void copiarDatos(ProductoRequest peticion, Producto producto) {
        Categoria categoria = categoriaService.buscar(peticion.getCategoriaId());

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
