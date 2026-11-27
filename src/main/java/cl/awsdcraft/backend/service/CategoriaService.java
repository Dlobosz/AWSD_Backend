package cl.awsdcraft.backend.service;

import cl.awsdcraft.backend.model.Categoria;
import cl.awsdcraft.backend.dto.CategoriaDTO;
import cl.awsdcraft.backend.dto.CategoriaRequest;
import cl.awsdcraft.backend.exception.RecursoNoEncontradoException;
import cl.awsdcraft.backend.exception.ReglaNegocioException;
import cl.awsdcraft.backend.repository.CategoriaRepository;
import cl.awsdcraft.backend.repository.ProductoRepository;
import java.text.Normalizer;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Logica de negocio del mantenedor de categorias. */
@Service
@Transactional
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaDTO> listar() {
        return categoriaRepository.findAllByOrderByNombreAsc().stream()
                .map(categoria -> CategoriaDTO.de(categoria,
                        productoRepository.countByCategoriaId(categoria.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaDTO obtener(Long id) {
        Categoria categoria = buscar(id);
        return CategoriaDTO.de(categoria, productoRepository.countByCategoriaId(id));
    }

    @Transactional(readOnly = true)
    public CategoriaDTO obtenerPorSlug(String slug) {
        Categoria categoria = categoriaRepository.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoría " + slug + "."));
        return CategoriaDTO.de(categoria, productoRepository.countByCategoriaId(categoria.getId()));
    }

    public CategoriaDTO crear(CategoriaRequest peticion) {
        String slug = resolverSlug(peticion);

        if (categoriaRepository.existsBySlug(slug)) {
            throw new ReglaNegocioException("Ya existe una categoría con el identificador " + slug + ".");
        }

        Categoria categoria = new Categoria(
                peticion.getNombre().trim(), slug, peticion.getDescripcion(), peticion.getImagen());

        return CategoriaDTO.de(categoriaRepository.save(categoria), 0);
    }

    public CategoriaDTO actualizar(Long id, CategoriaRequest peticion) {
        Categoria categoria = buscar(id);
        String slug = resolverSlug(peticion);

        if (categoriaRepository.existsBySlugAndIdNot(slug, id)) {
            throw new ReglaNegocioException("Ya existe otra categoría con el identificador " + slug + ".");
        }

        categoria.setNombre(peticion.getNombre().trim());
        categoria.setSlug(slug);
        categoria.setDescripcion(peticion.getDescripcion());
        categoria.setImagen(peticion.getImagen());

        return CategoriaDTO.de(categoria, productoRepository.countByCategoriaId(id));
    }

    /** No se permite borrar una categoria que todavia tiene productos asociados. */
    public void eliminar(Long id) {
        Categoria categoria = buscar(id);

        if (productoRepository.existsByCategoriaId(id)) {
            throw new ReglaNegocioException(
                    "No se puede eliminar la categoría " + categoria.getNombre()
                            + " porque tiene productos asociados.");
        }

        categoriaRepository.delete(categoria);
    }

    @Transactional(readOnly = true)
    public Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> RecursoNoEncontradoException.de("la categoría", id));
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
