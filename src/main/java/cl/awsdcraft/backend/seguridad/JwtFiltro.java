package cl.awsdcraft.backend.seguridad;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Se ejecuta una vez por peticion: lee la cabecera "Authorization: Bearer token",
 * valida el JWT y, si es correcto, deja al usuario autenticado en el contexto de seguridad.
 * Si no hay token o es invalido, la peticion sigue como anonima y las reglas de acceso deciden.
 */
@Component
public class JwtFiltro extends OncePerRequestFilter {

    private static final String CABECERA = "Authorization";
    private static final String PREFIJO = "Bearer ";

    private final JwtServicio jwtServicio;
    private final UsuarioDetallesServicio usuarioDetallesServicio;

    public JwtFiltro(JwtServicio jwtServicio, UsuarioDetallesServicio usuarioDetallesServicio) {
        this.jwtServicio = jwtServicio;
        this.usuarioDetallesServicio = usuarioDetallesServicio;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest peticion,
                                    @NonNull HttpServletResponse respuesta,
                                    @NonNull FilterChain cadena) throws ServletException, IOException {

        String token = extraerToken(peticion);

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            String correo = jwtServicio.correoDelToken(token);
            if (correo != null) {
                try {
                    UserDetails detalles = usuarioDetallesServicio.loadUserByUsername(correo);
                    UsernamePasswordAuthenticationToken autenticacion =
                            new UsernamePasswordAuthenticationToken(detalles, null, detalles.getAuthorities());
                    autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(peticion));
                    SecurityContextHolder.getContext().setAuthentication(autenticacion);
                } catch (Exception ex) {
                    // El usuario del token ya no existe: la peticion continua sin autenticar.
                    SecurityContextHolder.clearContext();
                }
            }
        }

        cadena.doFilter(peticion, respuesta);
    }

    private String extraerToken(HttpServletRequest peticion) {
        String cabecera = peticion.getHeader(CABECERA);
        if (cabecera != null && cabecera.startsWith(PREFIJO)) {
            return cabecera.substring(PREFIJO.length()).trim();
        }
        return null;
    }
}
