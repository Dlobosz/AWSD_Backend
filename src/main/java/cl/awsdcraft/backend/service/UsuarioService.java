package cl.awsdcraft.backend.service;

import cl.awsdcraft.backend.model.Rol;
import cl.awsdcraft.backend.model.Usuario;
import cl.awsdcraft.backend.dto.RegistroRequest;
import cl.awsdcraft.backend.dto.UsuarioDTO;
import cl.awsdcraft.backend.dto.UsuarioRequest;
import cl.awsdcraft.backend.exception.RecursoNoEncontradoException;
import cl.awsdcraft.backend.exception.ReglaNegocioException;
import cl.awsdcraft.backend.repository.BoletaRepository;
import cl.awsdcraft.backend.repository.RefreshTokenRepository;
import cl.awsdcraft.backend.repository.UsuarioRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Logica de negocio del mantenedor de usuarios y del registro publico de clientes. */
@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final BoletaRepository boletaRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository,
                           BoletaRepository boletaRepository,
                           RefreshTokenRepository refreshTokenRepository,
                           PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.boletaRepository = boletaRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listar() {
        return usuarioRepository.findAllByOrderByIdAsc().stream().map(UsuarioDTO::de).toList();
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

        if (usuarioRepository.existsByRun(run)) {
            throw new ReglaNegocioException("Ya existe un usuario con el RUN " + run + ".");
        }
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ReglaNegocioException("Ya existe un usuario con el correo " + correo + ".");
        }

        Usuario usuario = new Usuario();
        usuario.setRun(run);
        usuario.setCorreo(correo);
        usuario.setPassword(passwordEncoder.encode(peticion.getPassword()));
        usuario.setRol(peticion.getRol() == null ? Rol.CLIENTE : peticion.getRol());
        copiarDatosPersonales(usuario, peticion);

        return UsuarioDTO.de(usuarioRepository.save(usuario));
    }

    /** Registro publico de la tienda: el rol siempre queda como CLIENTE. */
    public Usuario registrarCliente(RegistroRequest peticion) {
        validarRun(peticion.getRun());

        String run = peticion.getRun().trim().toUpperCase();
        String correo = peticion.getCorreo().trim().toLowerCase();

        if (usuarioRepository.existsByRun(run)) {
            throw new ReglaNegocioException("Ya existe una cuenta registrada con ese RUN.");
        }
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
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

        return usuarioRepository.save(usuario);
    }

    /** Al editar, una contrasena vacia significa "dejar la que ya tenia". */
    public UsuarioDTO actualizar(Long id, UsuarioRequest peticion) {
        Usuario usuario = buscar(id);
        validarRun(peticion.getRun());

        String run = peticion.getRun().trim().toUpperCase();
        String correo = peticion.getCorreo().trim().toLowerCase();

        if (usuarioRepository.existsByRunAndIdNot(run, id)) {
            throw new ReglaNegocioException("Ya existe otro usuario con el RUN " + run + ".");
        }
        if (usuarioRepository.existsByCorreoIgnoreCaseAndIdNot(correo, id)) {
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
        if (!boletaRepository.findByUsuarioIdOrderByFechaDesc(id).isEmpty()) {
            throw new ReglaNegocioException(
                    "No se puede eliminar a " + usuario.nombreCompleto() + " porque tiene compras registradas.");
        }

        refreshTokenRepository.deleteByUsuarioId(id);
        usuarioRepository.delete(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> RecursoNoEncontradoException.de("el usuario", id));
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorCorreo(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un usuario con el correo " + correo));
    }

    private boolean esElUnicoAdmin(Usuario usuario) {
        return usuarioRepository.findAll().stream()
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
