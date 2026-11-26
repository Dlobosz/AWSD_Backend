package cl.awsdcraft.backend.web;

import cl.awsdcraft.backend.dto.CategoriaDTO;
import cl.awsdcraft.backend.dto.CategoriaRequest;
import cl.awsdcraft.backend.servicio.CategoriaServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** CRUD de categorias. La lectura es publica; la gestion es solo del administrador. */
@RestController
@RequestMapping("/api/v1/categorias")
@Tag(name = "Categorias", description = "Categorias del catalogo")
public class CategoriaControlador {

    private final CategoriaServicio categoriaServicio;

    public CategoriaControlador(CategoriaServicio categoriaServicio) {
        this.categoriaServicio = categoriaServicio;
    }

    @GetMapping
    @Operation(summary = "Listar categorias",
            description = "Devuelve las categorias con la cantidad de productos de cada una.",
            security = {})
    @ApiResponse(responseCode = "200", description = "Listado de categorias")
    public List<CategoriaDTO> listar() {
        return categoriaServicio.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una categoria por id", security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Categoria encontrada"),
            @ApiResponse(responseCode = "404", description = "La categoria no existe")
    })
    public CategoriaDTO obtener(@PathVariable Long id) {
        return categoriaServicio.obtener(id);
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "Obtener una categoria por slug",
            description = "Usado por la tienda para armar las URLs legibles, por ejemplo /categorias/teclados.",
            security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Categoria encontrada"),
            @ApiResponse(responseCode = "404", description = "La categoria no existe")
    })
    public CategoriaDTO obtenerPorSlug(@PathVariable String slug) {
        return categoriaServicio.obtenerPorSlug(slug);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear una categoria", description = "Solo el administrador.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Categoria creada"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso"),
            @ApiResponse(responseCode = "409", description = "Ya existe una categoria con ese identificador")
    })
    public ResponseEntity<CategoriaDTO> crear(@Valid @RequestBody CategoriaRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoriaServicio.crear(peticion));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar una categoria", description = "Solo el administrador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Categoria actualizada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso"),
            @ApiResponse(responseCode = "404", description = "La categoria no existe")
    })
    public CategoriaDTO actualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest peticion) {
        return categoriaServicio.actualizar(id, peticion);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar una categoria",
            description = "Solo el administrador y solo si la categoria no tiene productos asociados.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Categoria eliminada"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso"),
            @ApiResponse(responseCode = "404", description = "La categoria no existe"),
            @ApiResponse(responseCode = "409", description = "La categoria tiene productos asociados")
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        categoriaServicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
