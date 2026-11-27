package cl.awsdcraft.backend.service;

import cl.awsdcraft.backend.model.RefreshToken;
import cl.awsdcraft.backend.model.Usuario;
import cl.awsdcraft.backend.dto.AuthResponse;
import cl.awsdcraft.backend.dto.LoginRequest;
import cl.awsdcraft.backend.dto.RegistroRequest;
import cl.awsdcraft.backend.dto.UsuarioDTO;
import cl.awsdcraft.backend.repository.RefreshTokenRepository;
import cl.awsdcraft.backend.security.JwtService;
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
public class AutenticacionService {

    private final AuthenticationManager authenticationManager;
    private final UsuarioService usuarioService;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final long duracionRefrescoDias;

    public AutenticacionService(AuthenticationManager authenticationManager,
                                 UsuarioService usuarioService,
                                 JwtService jwtService,
                                 RefreshTokenRepository refreshTokenRepository,
                                 @Value("${awsdcraft.jwt.duracion-refresco-dias}") long duracionRefrescoDias) {
        this.authenticationManager = authenticationManager;
        this.usuarioService = usuarioService;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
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

        return emitirTokens(usuarioService.buscarPorCorreo(correo));
    }

    /** Crea la cuenta del cliente y lo deja con la sesion ya iniciada. */
    public AuthResponse registrar(RegistroRequest peticion) {
        return emitirTokens(usuarioService.registrarCliente(peticion));
    }

    /** Entrega un nuevo access token a partir de un refresh token vigente. */
    public AuthResponse refrescar(String refreshToken) {
        RefreshToken guardado = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new BadCredentialsException("El refresh token no es válido."));

        if (!guardado.estaVigente()) {
            refreshTokenRepository.delete(guardado);
            throw new BadCredentialsException("La sesión expiró, vuelve a iniciar sesión.");
        }

        // Rotacion: el refresh token usado se descarta y se entrega uno nuevo.
        refreshTokenRepository.delete(guardado);
        return emitirTokens(guardado.getUsuario());
    }

    /** Cierra la sesion revocando el refresh token en el servidor. */
    public void logout(String refreshToken) {
        refreshTokenRepository.findByToken(refreshToken).ifPresent(refreshTokenRepository::delete);
    }

    public UsuarioDTO perfil(Usuario usuario) {
        return UsuarioDTO.de(usuario);
    }

    private AuthResponse emitirTokens(Usuario usuario) {
        String accessToken = jwtService.generarToken(usuario);

        RefreshToken refresh = new RefreshToken(
                UUID.randomUUID().toString(),
                usuario,
                Instant.now().plus(duracionRefrescoDias, ChronoUnit.DAYS));
        refreshTokenRepository.save(refresh);

        return AuthResponse.de(
                accessToken,
                refresh.getToken(),
                jwtService.duracionAccesoSegundos(),
                UsuarioDTO.de(usuario));
    }
}
