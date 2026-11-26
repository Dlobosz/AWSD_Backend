package cl.awsdcraft.backend.servicio;

import cl.awsdcraft.backend.dominio.Categoria;
import cl.awsdcraft.backend.dto.CategoriaDTO;
import cl.awsdcraft.backend.dto.CategoriaRequest;
import cl.awsdcraft.backend.excepcion.RecursoNoEncontradoException;
import cl.awsdcraft.backend.excepcion.ReglaNegocioException;
import cl.awsdcraft.backend.repositorio.CategoriaRepositorio;
import cl.awsdcraft.backend.repositorio.ProductoRepositorio;
import java.text.Normalizer;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Logica de negocio del mantenedor de categorias. */
@Service
@Transactional
public class CategoriaServicio {

    private final CategoriaRepositorio categoriaRepositorio;
    private final ProductoRepositorio productoRepositorio;

    public CategoriaServicio(CategoriaRepositorio categoriaRepositorio, ProductoRepositorio productoRepositorio) {
        this.categoriaRepositorio = categoriaRepositorio;
        this.productoRepositorio = productoRepositorio;
    }

    @Transactional(readOnly = true)
    public List<CategoriaDTO> listar() {
        return categoriaRepositorio.findAllByOrderByNombreAsc().stream()
                .map(categoria -> CategoriaDTO.de(categoria,
                        productoRepositorio.countByCategoriaId(categoria.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaDTO obtener(Long id) {
        Categoria categoria = buscar(id);
        return CategoriaDTO.de(categoria, productoRepositorio.countByCategoriaId(id));
    }

    @Transactional(readOnly = true)
    public CategoriaDTO obtenerPorSlug(String slug) {
        Categoria categoria = categoriaRepositorio.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoria " + slug + "."));
        return CategoriaDTO.de(categoria, productoRepositorio.countByCategoriaId(categoria.getId()));
    }

    public CategoriaDTO crear(CategoriaRequest peticion) {
        String slug = resolverSlug(peticion);

        if (categoriaRepositorio.existsBySlug(slug)) {
            throw new ReglaNegocioException("Ya existe una categoria con el identificador " + slug + ".");
        }

        Categoria categoria = new Categoria(
                peticion.getNombre().trim(), slug, peticion.getDescripcion(), peticion.getImagen());

        return CategoriaDTO.de(categoriaRepositorio.save(categoria), 0);
    }

    public CategoriaDTO actualizar(Long id, CategoriaRequest peticion) {
        Categoria categoria = buscar(id);
        String slug = resolverSlug(peticion);

        if (categoriaRepositorio.existsBySlugAndIdNot(slug, id)) {
            throw new ReglaNegocioException("Ya existe otra categoria con el identificador " + slug + ".");
        }

        categoria.setNombre(peticion.getNombre().trim());
        categoria.setSlug(slug);
        categoria.setDescripcion(peticion.getDescripcion());
        categoria.setImagen(peticion.getImagen());

        return CategoriaDTO.de(categoria, productoRepositorio.countByCategoriaId(id));
    }

    /** No se permite borrar una categoria que todavia tiene productos asociados. */
    public void eliminar(Long id) {
        Categoria categoria = buscar(id);

        if (productoRepositorio.existsByCategoriaId(id)) {
            throw new ReglaNegocioException(
                    "No se puede eliminar la categoria " + categoria.getNombre()
                            + " porque tiene productos asociados.");
        }

        categoriaRepositorio.delete(categoria);
    }

    @Transactional(readOnly = true)
    public Categoria buscar(Long id) {
        return categoriaRepositorio.findById(id)
                .orElseThrow(() -> RecursoNoEncontradoException.de("la categoria", id));
    }

    /** Si no viene slug, se genera a partir del nombre: "Keycaps Premium" -> "keycaps-premium". */
    private String resolverSlug(CategoriaRequest peticion) {
        if (peticion.getSlug() != null && !peticion.getSlug().isBlank()) {
            return peticion.getSlug().trim().toLowerCase();
        }
        return generarSlug(peticion.getNombre());
    }

    static String generarSlug(String texto) {
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return sinTildes.trim().toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}
