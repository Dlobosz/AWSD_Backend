package cl.awsdcraft.backend.servicio;

import cl.awsdcraft.backend.dominio.RefreshToken;
import cl.awsdcraft.backend.dominio.Usuario;
import cl.awsdcraft.backend.dto.AuthResponse;
import cl.awsdcraft.backend.dto.LoginRequest;
import cl.awsdcraft.backend.dto.RegistroRequest;
import cl.awsdcraft.backend.dto.UsuarioDTO;
import cl.awsdcraft.backend.repositorio.RefreshTokenRepositorio;
import cl.awsdcraft.backend.seguridad.JwtServicio;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inicio de sesion, registro, renovacion y cierre de sesion.
 *
 * Se entregan dos tokens:
 *  - accessToken: JWT de corta duracion (15 minutos) que acompana cada peticion.
 *  - refreshToken: cadena guardada en la base de datos, de mayor duracion, que permite
 *    pedir un nuevo accessToken sin volver a escribir la contrasena y que se puede revocar.
 */
@Service
@Transactional
public class AutenticacionServicio {

    private final AuthenticationManager authenticationManager;
    private final UsuarioServicio usuarioServicio;
    private final JwtServicio jwtServicio;
    private final RefreshTokenRepositorio refreshTokenRepositorio;
    private final long duracionRefrescoDias;

    public AutenticacionServicio(AuthenticationManager authenticationManager,
                                 UsuarioServicio usuarioServicio,
                                 JwtServicio jwtServicio,
                                 RefreshTokenRepositorio refreshTokenRepositorio,
                                 @Value("${awsdcraft.jwt.duracion-refresco-dias}") long duracionRefrescoDias) {
        this.authenticationManager = authenticationManager;
        this.usuarioServicio = usuarioServicio;
        this.jwtServicio = jwtServicio;
        this.refreshTokenRepositorio = refreshTokenRepositorio;
        this.duracionRefrescoDias = duracionRefrescoDias;
    }

    /** Valida las credenciales y entrega el par de tokens. */
    public AuthResponse login(LoginRequest peticion) {
        String correo = peticion.getCorreo().trim().toLowerCase();

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(correo, peticion.getPassword()));
        } catch (AuthenticationException ex) {
            // Mismo mensaje para correo inexistente y contrasena incorrecta: no se revela cual fallo.
            throw new BadCredentialsException("Correo o contraseña incorrectos.");
        }

        return emitirTokens(usuarioServicio.buscarPorCorreo(correo));
    }

    /** Crea la cuenta del cliente y lo deja con la sesion ya iniciada. */
    public AuthResponse registrar(RegistroRequest peticion) {
        return emitirTokens(usuarioServicio.registrarCliente(peticion));
    }

    /** Entrega un nuevo access token a partir de un refresh token vigente. */
    public AuthResponse refrescar(String refreshToken) {
        RefreshToken guardado = refreshTokenRepositorio.findByToken(refreshToken)
                .orElseThrow(() -> new BadCredentialsException("El refresh token no es válido."));

        if (!guardado.estaVigente()) {
            refreshTokenRepositorio.delete(guardado);
            throw new BadCredentialsException("La sesión expiró, vuelve a iniciar sesión.");
        }

        // Rotacion: el refresh token usado se descarta y se entrega uno nuevo.
        refreshTokenRepositorio.delete(guardado);
        return emitirTokens(guardado.getUsuario());
    }

    /** Cierra la sesion revocando el refresh token en el servidor. */
    public void logout(String refreshToken) {
        refreshTokenRepositorio.findByToken(refreshToken).ifPresent(refreshTokenRepositorio::delete);
    }

    public UsuarioDTO perfil(Usuario usuario) {
        return UsuarioDTO.de(usuario);
    }

    private AuthResponse emitirTokens(Usuario usuario) {
        String accessToken = jwtServicio.generarToken(usuario);

        RefreshToken refresh = new RefreshToken(
                UUID.randomUUID().toString(),
                usuario,
                Instant.now().plus(duracionRefrescoDias, ChronoUnit.DAYS));
        refreshTokenRepositorio.save(refresh);

        return AuthResponse.de(
                accessToken,
                refresh.getToken(),
                jwtServicio.duracionAccesoSegundos(),
                UsuarioDTO.de(usuario));
    }
}
