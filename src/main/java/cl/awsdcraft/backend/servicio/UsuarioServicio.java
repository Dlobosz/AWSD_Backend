package cl.awsdcraft.backend.servicio;

import cl.awsdcraft.backend.dominio.Rol;
import cl.awsdcraft.backend.dominio.Usuario;
import cl.awsdcraft.backend.dto.RegistroRequest;
import cl.awsdcraft.backend.dto.UsuarioDTO;
import cl.awsdcraft.backend.dto.UsuarioRequest;
import cl.awsdcraft.backend.excepcion.RecursoNoEncontradoException;
import cl.awsdcraft.backend.excepcion.ReglaNegocioException;
import cl.awsdcraft.backend.repositorio.BoletaRepositorio;
import cl.awsdcraft.backend.repositorio.RefreshTokenRepositorio;
import cl.awsdcraft.backend.repositorio.UsuarioRepositorio;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Logica de negocio del mantenedor de usuarios y del registro publico de clientes. */
@Service
@Transactional
public class UsuarioServicio {

    private final UsuarioRepositorio usuarioRepositorio;
    private final BoletaRepositorio boletaRepositorio;
    private final RefreshTokenRepositorio refreshTokenRepositorio;
    private final PasswordEncoder passwordEncoder;

    public UsuarioServicio(UsuarioRepositorio usuarioRepositorio,
                           BoletaRepositorio boletaRepositorio,
                           RefreshTokenRepositorio refreshTokenRepositorio,
                           PasswordEncoder passwordEncoder) {
        this.usuarioRepositorio = usuarioRepositorio;
        this.boletaRepositorio = boletaRepositorio;
        this.refreshTokenRepositorio = refreshTokenRepositorio;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listar() {
        return usuarioRepositorio.findAllByOrderByIdAsc().stream().map(UsuarioDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDTO obtener(Long id) {
        return UsuarioDTO.de(buscar(id));
    }

    /** Alta desde el mantenedor: aqui el administrador si puede elegir el rol. */
    public UsuarioDTO crear(UsuarioRequest peticion) {
        validarRun(peticion.getRun());
        validarPasswordObligatoria(peticion.getPassword());

        String run = peticion.getRun().trim().toUpperCase();
        String correo = peticion.getCorreo().trim().toLowerCase();

        if (usuarioRepositorio.existsByRun(run)) {
            throw new ReglaNegocioException("Ya existe un usuario con el RUN " + run + ".");
        }
        if (usuarioRepositorio.existsByCorreoIgnoreCase(correo)) {
            throw new ReglaNegocioException("Ya existe un usuario con el correo " + correo + ".");
        }

        Usuario usuario = new Usuario();
        usuario.setRun(run);
        usuario.setCorreo(correo);
        usuario.setPassword(passwordEncoder.encode(peticion.getPassword()));
        usuario.setRol(peticion.getRol() == null ? Rol.CLIENTE : peticion.getRol());
        copiarDatosPersonales(usuario, peticion);

        return UsuarioDTO.de(usuarioRepositorio.save(usuario));
    }

    /** Registro publico de la tienda: el rol siempre queda como CLIENTE. */
    public Usuario registrarCliente(RegistroRequest peticion) {
        validarRun(peticion.getRun());

        String run = peticion.getRun().trim().toUpperCase();
        String correo = peticion.getCorreo().trim().toLowerCase();

        if (usuarioRepositorio.existsByRun(run)) {
            throw new ReglaNegocioException("Ya existe una cuenta registrada con ese RUN.");
        }
        if (usuarioRepositorio.existsByCorreoIgnoreCase(correo)) {
            throw new ReglaNegocioException("Ya existe una cuenta registrada con ese correo.");
        }

        Usuario usuario = new Usuario();
        usuario.setRun(run);
        usuario.setNombre(peticion.getNombre().trim());
        usuario.setApellidos(peticion.getApellidos().trim());
        usuario.setCorreo(correo);
        usuario.setPassword(passwordEncoder.encode(peticion.getPassword()));
        usuario.setFechaNacimiento(peticion.getFechaNacimiento());
        usuario.setRegion(peticion.getRegion());
        usuario.setComuna(peticion.getComuna());
        usuario.setDireccion(peticion.getDireccion());
        usuario.setRol(Rol.CLIENTE);

        return usuarioRepositorio.save(usuario);
    }

    /** Al editar, una contrasena vacia significa "dejar la que ya tenia". */
    public UsuarioDTO actualizar(Long id, UsuarioRequest peticion) {
        Usuario usuario = buscar(id);
        validarRun(peticion.getRun());

        String run = peticion.getRun().trim().toUpperCase();
        String correo = peticion.getCorreo().trim().toLowerCase();

        if (usuarioRepositorio.existsByRunAndIdNot(run, id)) {
            throw new ReglaNegocioException("Ya existe otro usuario con el RUN " + run + ".");
        }
        if (usuarioRepositorio.existsByCorreoIgnoreCaseAndIdNot(correo, id)) {
            throw new ReglaNegocioException("Ya existe otro usuario con el correo " + correo + ".");
        }

        usuario.setRun(run);
        usuario.setCorreo(correo);
        copiarDatosPersonales(usuario, peticion);

        if (peticion.getPassword() != null && !peticion.getPassword().isBlank()) {
            usuario.setPassword(passwordEncoder.encode(peticion.getPassword()));
        }

        if (peticion.getRol() != null) {
            // No se permite quitar el ultimo administrador: el sistema quedaria sin acceso total.
            if (usuario.getRol() == Rol.ADMIN && peticion.getRol() != Rol.ADMIN && esElUnicoAdmin(usuario)) {
                throw new ReglaNegocioException("Debe quedar al menos un administrador en el sistema.");
            }
            usuario.setRol(peticion.getRol());
        }

        return UsuarioDTO.de(usuario);
    }

    public void eliminar(Long id) {
        Usuario usuario = buscar(id);

        if (usuario.getRol() == Rol.ADMIN && esElUnicoAdmin(usuario)) {
            throw new ReglaNegocioException("No se puede eliminar al único administrador del sistema.");
        }
        if (!boletaRepositorio.findByUsuarioIdOrderByFechaDesc(id).isEmpty()) {
            throw new ReglaNegocioException(
                    "No se puede eliminar a " + usuario.nombreCompleto() + " porque tiene compras registradas.");
        }

        refreshTokenRepositorio.deleteByUsuarioId(id);
        usuarioRepositorio.delete(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario buscar(Long id) {
        return usuarioRepositorio.findById(id)
                .orElseThrow(() -> RecursoNoEncontradoException.de("el usuario", id));
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorCorreo(String correo) {
        return usuarioRepositorio.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un usuario con el correo " + correo));
    }

    private boolean esElUnicoAdmin(Usuario usuario) {
        return usuarioRepositorio.findAll().stream()
                .filter(otro -> otro.getRol() == Rol.ADMIN)
                .noneMatch(otro -> !otro.getId().equals(usuario.getId()));
    }

    private void copiarDatosPersonales(Usuario usuario, UsuarioRequest peticion) {
        usuario.setNombre(peticion.getNombre().trim());
        usuario.setApellidos(peticion.getApellidos().trim());
        usuario.setFechaNacimiento(peticion.getFechaNacimiento());
        usuario.setRegion(peticion.getRegion());
        usuario.setComuna(peticion.getComuna());
        usuario.setDireccion(peticion.getDireccion());
    }

    private void validarRun(String run) {
        if (!ValidadorRun.esValido(run)) {
            throw new ReglaNegocioException("El RUN ingresado no es válido (dígito verificador incorrecto).");
        }
    }

    private void validarPasswordObligatoria(String password) {
        if (password == null || password.isBlank()) {
            throw new ReglaNegocioException("La contraseña es obligatoria al crear un usuario.");
        }
    }
}
