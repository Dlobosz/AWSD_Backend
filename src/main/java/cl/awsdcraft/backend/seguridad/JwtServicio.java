package cl.awsdcraft.backend.seguridad;

import cl.awsdcraft.backend.dominio.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Crea y valida los JSON Web Token.
 *
 * El token lleva firmado el correo del usuario (subject), su id y su rol. Como va firmado
 * con una clave que solo conoce el servidor, el cliente no puede modificarlo sin invalidarlo.
 */
@Service
public class JwtServicio {

    private final SecretKey clave;
    private final long duracionAccesoMs;

    public JwtServicio(
            @Value("${awsdcraft.jwt.secreto}") String secreto,
            @Value("${awsdcraft.jwt.duracion-acceso-minutos}") long duracionAccesoMinutos) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.duracionAccesoMs = duracionAccesoMinutos * 60_000;
    }

    /** Genera el access token con el que se firman todas las peticiones protegidas. */
    public String generarToken(Usuario usuario) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(usuario.getCorreo())
                .claim("id", usuario.getId())
                .claim("rol", usuario.getRol().name())
                .claim("nombre", usuario.nombreCompleto())
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + duracionAccesoMs))
                .signWith(clave)
                .compact();
    }

    /** Duracion del access token en segundos (la informa la respuesta de login). */
    public long duracionAccesoSegundos() {
        return duracionAccesoMs / 1000;
    }

    /** Devuelve el correo del usuario, o null si el token es invalido o esta vencido. */
    public String correoDelToken(String token) {
        try {
            return leerClaims(token).getSubject();
        } catch (JwtException | IllegalArgumentException ex) {
            return null;
        }
    }

    public boolean esValido(String token) {
        return correoDelToken(token) != null;
    }

    private Claims leerClaims(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
