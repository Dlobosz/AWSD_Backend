package cl.awsdcraft.backend.config;

import cl.awsdcraft.backend.model.Categoria;
import cl.awsdcraft.backend.model.Producto;
import cl.awsdcraft.backend.model.Rol;
import cl.awsdcraft.backend.model.Usuario;
import cl.awsdcraft.backend.repository.CategoriaRepository;
import cl.awsdcraft.backend.repository.ProductoRepository;
import cl.awsdcraft.backend.repository.UsuarioRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga los datos con los que arranca el sistema: los tres usuarios de prueba
 * (uno por rol), las categorias y el catalogo de productos.
 *
 * Solo se ejecuta si las tablas estan vacias, de modo que al reiniciar la aplicacion
 * no se duplica nada ni se pierden los cambios hechos desde el panel.
 */
@Configuration
@ConditionalOnProperty(name = "awsdcraft.datos-iniciales", havingValue = "true", matchIfMissing = true)
public class DatosIniciales {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    @Bean
    @Transactional
    public ApplicationRunner cargarDatos(UsuarioRepository usuarioRepository,
                                         CategoriaRepository categoriaRepository,
                                         ProductoRepository productoRepository,
                                         PasswordEncoder passwordEncoder) {
        return argumentos -> {
            if (usuarioRepository.count() == 0) {
                crearUsuarios(usuarioRepository, passwordEncoder);
            }
            if (categoriaRepository.count() == 0) {
                crearCategorias(categoriaRepository);
            }
            if (productoRepository.count() == 0) {
                crearProductos(categoriaRepository, productoRepository);
            }
        };
    }

    private void crearUsuarios(UsuarioRepository repositorio, PasswordEncoder passwordEncoder) {
        repositorio.save(usuario("190110222", "Diego", "Lobos Ortiz", "diegolobos@gmail.com",
                "Admin123", Rol.ADMIN, "Región Metropolitana de Santiago", "Santiago",
                "Av. Principal 123", passwordEncoder));

        repositorio.save(usuario("156789038", "Camila", "Reyes Pérez", "camila.reyes@duoc.cl",
                "Vende123", Rol.VENDEDOR, "Región de Valparaíso", "Viña del Mar",
                "Calle Los Álamos 456", passwordEncoder));

        repositorio.save(usuario("178234560", "Javier", "Muñoz Soto", "javier.munoz@gmail.com",
                "Clien123", Rol.CLIENTE, "Región del Biobío", "Concepción",
                "Pasaje Las Rosas 789", passwordEncoder));

        log.info("Datos iniciales: se crearon 3 usuarios de prueba (administrador, vendedor y cliente).");
    }

    private Usuario usuario(String run, String nombre, String apellidos, String correo, String password,
                            Rol rol, String region, String comuna, String direccion,
                            PasswordEncoder passwordEncoder) {
        Usuario usuario = new Usuario();
        usuario.setRun(run);
        usuario.setNombre(nombre);
        usuario.setApellidos(apellidos);
        usuario.setCorreo(correo);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setRol(rol);
        usuario.setRegion(region);
        usuario.setComuna(comuna);
        usuario.setDireccion(direccion);
        return usuario;
    }

    private void crearCategorias(CategoriaRepository repositorio) {
        repositorio.save(new Categoria("Teclados", "teclados",
                "Teclados mecánicos armados y listos para usar.", "teclado-87.webp"));
        repositorio.save(new Categoria("Kits", "kits",
                "Kits para armar tu propio teclado: case, PCB y plate.", "kit-65-montaje.jpg"));
        repositorio.save(new Categoria("Keycaps", "keycaps",
                "Sets de teclas en distintos perfiles y colores.", "keycaps-cherry.jpg"));
        repositorio.save(new Categoria("Switches", "switches",
                "Switches lineales, táctiles y clicky por pack.", "switch-lineal.webp"));
        repositorio.save(new Categoria("Accesorios", "accesorios",
                "Cables, reposamuñecas y herramientas.", "cable-usb-celeste.png"));

        log.info("Datos iniciales: se crearon 5 categorías.");
    }

    private void crearProductos(CategoriaRepository categoriaRepository, ProductoRepository productoRepository) {
        Map<String, Categoria> categorias = new LinkedHashMap<>();
        categoriaRepository.findAll().forEach(categoria -> categorias.put(categoria.getSlug(), categoria));

        productoRepository.save(producto("TCL-001", "Teclado TKL 87 teclas", categorias.get("teclados"),
                49990, 14, 3, 0, "Red (lineal)",
                "Teclado mecánico TenKeyLess de 87 teclas, PCB hot-swap, cable USB-C desmontable.",
                "teclado-87.webp", true));

        productoRepository.save(producto("TCL-002", "Teclado Full Size 108 teclas", categorias.get("teclados"),
                54990, 9, 3, 10, "Brown (táctil)",
                "Layout completo con teclado numérico, retroiluminación RGB por tecla.",
                "teclado-fullsize.jpg", false));

        productoRepository.save(producto("TCL-003", "Teclado 60% Compacto", categorias.get("teclados"),
                42990, 20, 5, 0, "Blue (clicky)",
                "El favorito para setups minimalistas: sin numpad, sin fila de función.",
                "teclado-60.jpg", false));

        productoRepository.save(producto("TCL-004", "Kit teclado 65% (case + PCB + plate)", categorias.get("kits"),
                65000, 11, 3, 0, "No incluye switches",
                "Case de aluminio, PCB hot-swap y plate de policarbonato. Compatible 3 y 5 pines.",
                "kit-65-montaje.jpg", true));

        productoRepository.save(producto("TCL-005", "Kit teclado 75% Gasket Mount", categorias.get("kits"),
                78000, 6, 2, 15, "No incluye switches",
                "Montaje gasket para un typing feel suave. Foam interno y estabilizadores lubricados.",
                "teclado-75-gasket.jpg", false));

        productoRepository.save(producto("TCL-006", "Set Keycaps PBT Cherry Profile", categorias.get("keycaps"),
                24990, 30, 8, 0, "N/A",
                "108 teclas en perfil Cherry, doble disparo (dye-sub), compatibles con ANSI 60% a Full Size.",
                "keycaps-cherry.jpg", true));

        productoRepository.save(producto("TCL-007", "Set Keycaps Primavera Pastel", categorias.get("keycaps"),
                27990, 18, 5, 20, "N/A",
                "Edición temática en tonos celestes, verdes y crema.",
                "keycaps-primavera.webp", true));

        productoRepository.save(producto("TCL-008", "Pack 90 Switches Lineales", categorias.get("switches"),
                18500, 40, 10, 0, "Lineal, 45g",
                "Switches pre-lubricados, ideales para escritura silenciosa y gaming rápido.",
                "switch-lineal.webp", false));

        productoRepository.save(producto("TCL-009", "Pack 90 Switches Táctiles", categorias.get("switches"),
                19500, 25, 8, 0, "Táctil, 55g",
                "El punto medio entre lineal y clicky: sientes el punto de actuación sin ruido.",
                "switch-tactil.png", false));

        productoRepository.save(producto("TCL-010", "Reposamuñecas Ergonómico", categorias.get("accesorios"),
                12990, 22, 6, 0, "N/A",
                "Espuma viscoelástica forrada en cuero vegano, reduce tensión de muñeca.",
                "reposamunecas.avif", false));

        productoRepository.save(producto("TCL-011", "Cable USB-C Coiled Celeste", categorias.get("accesorios"),
                9990, 2, 3, 0, "N/A",
                "Cable en espiral de 1.8m, conector aviador desmontable, en celeste de marca.",
                "cable-usb-celeste.png", false));

        productoRepository.save(producto("TCL-012", "Herramienta Extractora de Keycaps", categorias.get("accesorios"),
                4990, 50, 10, 0, "N/A",
                "Extractor de alambre que no raya tus keycaps. Incluye extractor de switches.",
                "extractor-keycap.jpg", false));

        log.info("Datos iniciales: se cargaron 12 productos en el catalogo.");
    }

    private Producto producto(String codigo, String nombre, Categoria categoria, int precio, int stock,
                              int stockCritico, int descuento, String tipoSwitch, String descripcion,
                              String imagen, boolean destacado) {
        Producto producto = new Producto();
        producto.setCodigo(codigo);
        producto.setNombre(nombre);
        producto.setCategoria(categoria);
        producto.setPrecio(precio);
        producto.setStock(stock);
        producto.setStockCritico(stockCritico);
        producto.setDescuento(descuento);
        producto.setTipoSwitch(tipoSwitch);
        producto.setDescripcion(descripcion);
        producto.setImagen(imagen);
        producto.setDestacado(destacado);
        return producto;
    }
}
