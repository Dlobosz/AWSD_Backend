package cl.awsdcraft.backend.servicio;

import cl.awsdcraft.backend.dominio.Boleta;
import cl.awsdcraft.backend.dominio.DetalleBoleta;
import cl.awsdcraft.backend.dominio.EstadoBoleta;
import cl.awsdcraft.backend.dominio.Producto;
import cl.awsdcraft.backend.dominio.Usuario;
import cl.awsdcraft.backend.dto.BoletaDTO;
import cl.awsdcraft.backend.dto.BoletaRequest;
import cl.awsdcraft.backend.dto.ItemOrdenRequest;
import cl.awsdcraft.backend.excepcion.RecursoNoEncontradoException;
import cl.awsdcraft.backend.excepcion.ReglaNegocioException;
import cl.awsdcraft.backend.repositorio.BoletaRepositorio;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Logica de negocio de las boletas de compra.
 *
 * Es el nucleo del sistema: valida el carrito, toma los precios de la base de datos
 * (nunca del navegador), descuenta el stock, numera la boleta y controla los cambios de estado.
 */
@Service
@Transactional
public class BoletaServicio {

    /** Medio de pago de prueba que simula un rechazo del banco (para demostracion). */
    private static final String PAGO_RECHAZADO = "rechazada";

    /** La numeracion de boletas parte en BOL-10001. */
    private static final int NUMERO_INICIAL = 10000;

    private final BoletaRepositorio boletaRepositorio;
    private final ProductoServicio productoServicio;

    public BoletaServicio(BoletaRepositorio boletaRepositorio, ProductoServicio productoServicio) {
        this.boletaRepositorio = boletaRepositorio;
        this.productoServicio = productoServicio;
    }

    /**
     * Registra una compra.
     *
     * @param peticion datos del checkout (solo id de producto y cantidad por cada linea)
     * @param usuario  usuario autenticado, o null si la compra se hace como invitado
     */
    public BoletaDTO crear(BoletaRequest peticion, Usuario usuario) {
        Map<Long, Integer> cantidadesPorProducto = agruparItems(peticion.getItems());

        Boleta boleta = new Boleta();
        boleta.setUsuario(usuario);
        boleta.setNombre(peticion.getNombre().trim());
        boleta.setApellidos(peticion.getApellidos().trim());
        boleta.setCorreo(peticion.getCorreo().trim().toLowerCase());
        boleta.setCalle(peticion.getCalle().trim());
        boleta.setDepartamento(vacioANulo(peticion.getDepartamento()));
        boleta.setRegion(peticion.getRegion());
        boleta.setComuna(peticion.getComuna());
        boleta.setIndicaciones(vacioANulo(peticion.getIndicaciones()));
        boleta.setMetodoPago(peticion.getMetodoPago());

        List<Producto> productosAVender = new ArrayList<>();

        for (Map.Entry<Long, Integer> linea : cantidadesPorProducto.entrySet()) {
            Producto producto = productoServicio.buscar(linea.getKey());
            int cantidad = linea.getValue();

            if (!producto.hayStockPara(cantidad)) {
                throw new ReglaNegocioException("Stock insuficiente de " + producto.getNombre()
                        + ": quedan " + producto.getStock() + " unidades y pediste " + cantidad + ".");
            }

            boleta.agregarDetalle(new DetalleBoleta(producto, cantidad));
            productosAVender.add(producto);
        }

        boleta.calcularTotal();

        if (pagoRechazado(peticion.getMetodoPago())) {
            // Pago rechazado: la boleta queda registrada como evidencia, pero no se toca el stock.
            boleta.setEstado(EstadoBoleta.RECHAZADA);
        } else {
            boleta.setEstado(EstadoBoleta.PAGADA);
            for (DetalleBoleta detalle : boleta.getDetalles()) {
                detalle.getProducto().descontarStock(detalle.getCantidad());
            }
        }

        // Se graba primero para obtener el id y recien ahi se numera la boleta (BOL-10001,
        // BOL-10002, ...). El cambio de codigo se guarda solo, al cerrar la transaccion.
        Boleta guardada = boletaRepositorio.saveAndFlush(boleta);
        guardada.setCodigo(generarCodigo(guardada.getId()));

        return BoletaDTO.de(guardada);
    }

    @Transactional(readOnly = true)
    public List<BoletaDTO> listar(EstadoBoleta estado) {
        List<Boleta> boletas = estado == null
                ? boletaRepositorio.findAllByOrderByFechaDesc()
                : boletaRepositorio.findByEstadoOrderByFechaDesc(estado);
        return boletas.stream().map(BoletaDTO::de).toList();
    }

    /** Compras del usuario autenticado: las asociadas a su cuenta y las que hizo con su correo. */
    @Transactional(readOnly = true)
    public List<BoletaDTO> listarDelUsuario(Usuario usuario) {
        List<Boleta> propias = new ArrayList<>(boletaRepositorio.findByUsuarioIdOrderByFechaDesc(usuario.getId()));

        boletaRepositorio.findByCorreoIgnoreCaseOrderByFechaDesc(usuario.getCorreo()).stream()
                .filter(boleta -> propias.stream().noneMatch(otra -> otra.getId().equals(boleta.getId())))
                .forEach(propias::add);

        propias.sort((a, b) -> b.getFecha().compareTo(a.getFecha()));
        return propias.stream().map(BoletaDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public BoletaDTO obtener(Long id) {
        return BoletaDTO.de(buscar(id));
    }

    /** Una boleta solo la puede ver quien la compro, o un ADMIN / VENDEDOR. */
    @Transactional(readOnly = true)
    public boolean perteneceA(Long boletaId, Usuario usuario) {
        Boleta boleta = buscar(boletaId);
        boolean mismoUsuario = boleta.getUsuario() != null
                && boleta.getUsuario().getId().equals(usuario.getId());
        return mismoUsuario || boleta.getCorreo().equalsIgnoreCase(usuario.getCorreo());
    }

    /**
     * Cambia el estado respetando las transiciones permitidas.
     * Al anular una boleta vigente se repone el stock que se habia descontado.
     */
    public BoletaDTO cambiarEstado(Long id, EstadoBoleta nuevoEstado) {
        Boleta boleta = buscar(id);
        EstadoBoleta actual = boleta.getEstado();

        if (actual == nuevoEstado) {
            throw new ReglaNegocioException("La boleta ya se encuentra en estado " + actual + ".");
        }
        if (!actual.puedeCambiarA(nuevoEstado)) {
            throw new ReglaNegocioException(
                    "No se permite pasar una boleta de " + actual + " a " + nuevoEstado + ".");
        }

        if (nuevoEstado == EstadoBoleta.ANULADA) {
            for (DetalleBoleta detalle : boleta.getDetalles()) {
                if (detalle.getProducto() != null) {
                    detalle.getProducto().reponerStock(detalle.getCantidad());
                }
            }
        }

        boleta.setEstado(nuevoEstado);
        return BoletaDTO.de(boleta);
    }

    /** Solo se pueden borrar boletas que ya no afectan al inventario ni a las ventas. */
    public void eliminar(Long id) {
        Boleta boleta = buscar(id);

        if (boleta.getEstado() != EstadoBoleta.RECHAZADA && boleta.getEstado() != EstadoBoleta.ANULADA) {
            throw new ReglaNegocioException(
                    "Solo se pueden eliminar boletas rechazadas o anuladas. Anulala primero.");
        }

        boletaRepositorio.delete(boleta);
    }

    @Transactional(readOnly = true)
    public Boleta buscar(Long id) {
        return boletaRepositorio.findById(id)
                .orElseThrow(() -> RecursoNoEncontradoException.de("la boleta", id));
    }

    /** Suma las cantidades si el mismo producto viene repetido en el carrito. */
    private Map<Long, Integer> agruparItems(List<ItemOrdenRequest> items) {
        Map<Long, Integer> agrupados = new HashMap<>();
        for (ItemOrdenRequest item : items) {
            agrupados.merge(item.getProductoId(), item.getCantidad(), Integer::sum);
        }
        return agrupados;
    }

    private boolean pagoRechazado(String metodoPago) {
        return metodoPago != null && metodoPago.toLowerCase().contains(PAGO_RECHAZADO);
    }

    private String generarCodigo(Long id) {
        return "BOL-" + (NUMERO_INICIAL + id);
    }

    private String vacioANulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
