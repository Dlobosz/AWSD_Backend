package cl.awsdcraft.backend.web;

import cl.awsdcraft.backend.dto.ProductoDTO;
import cl.awsdcraft.backend.dto.ProductoRequest;
import cl.awsdcraft.backend.servicio.ProductoServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CRUD del catalogo de productos.
 *
 * La lectura es publica (la tienda se puede mirar sin cuenta); crear, editar y eliminar
 * queda reservado al administrador mediante @PreAuthorize.
 */
@RestController
@RequestMapping("/api/v1/productos")
@Tag(name = "Productos", description = "Catálogo de productos de la tienda")
public class ProductoControlador {

    private final ProductoServicio productoServicio;

    public ProductoControlador(ProductoServicio productoServicio) {
        this.productoServicio = productoServicio;
    }

    @GetMapping
    @Operation(summary = "Listar productos",
            description = "Devuelve el catálogo. Admite filtrar por categoría (slug), por texto libre "
                    + "(nombre o código), por destacados o por productos en oferta.",
            security = {})
    @ApiResponse(responseCode = "200", description = "Listado de productos")
    public List<ProductoDTO> listar(
            @Parameter(description = "Slug de la categoría, por ejemplo teclados")
            @RequestParam(required = false) String categoria,
            @Parameter(description = "Texto a buscar en el nombre o el código")
            @RequestParam(required = false) String q,
            @Parameter(description = "true para traer solo los productos destacados")
            @RequestParam(required = false) Boolean destacados,
            @Parameter(description = "true para traer solo los productos con descuento")
            @RequestParam(required = false) Boolean ofertas) {
        return productoServicio.listar(categoria, q, destacados, ofertas);
    }

    @GetMapping("/criticos")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Productos en stock crítico",
            description = "Productos cuyo stock llegó al mínimo definido. Solo para el administrador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de productos por reponer"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso")
    })
    public List<ProductoDTO> listarCriticos() {
        return productoServicio.listarCriticos();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un producto", security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "404", description = "El producto no existe")
    })
    public ProductoDTO obtener(@PathVariable Long id) {
        return productoServicio.obtener(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear un producto", description = "Solo el administrador.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso"),
            @ApiResponse(responseCode = "409", description = "El código ya existe")
    })
    public ResponseEntity<ProductoDTO> crear(@Valid @RequestBody ProductoRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productoServicio.crear(peticion));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar un producto", description = "Solo el administrador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso"),
            @ApiResponse(responseCode = "404", description = "El producto no existe")
    })
    public ProductoDTO actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest peticion) {
        return productoServicio.actualizar(id, peticion);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar un producto",
            description = "Solo el administrador. No se puede eliminar un producto que aparece en boletas.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso"),
            @ApiResponse(responseCode = "404", description = "El producto no existe"),
            @ApiResponse(responseCode = "409", description = "El producto tiene ventas registradas")
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        productoServicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
