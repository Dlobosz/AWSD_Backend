package cl.awsdcraft.backend.config;

import cl.awsdcraft.backend.exception.ErrorResponse;
import cl.awsdcraft.backend.security.JwtFilter;
import cl.awsdcraft.backend.security.UsuarioDetallesService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Configuracion de Spring Security.
 *
 * Reglas generales:
 *  - La API no usa sesiones: cada peticion se identifica con su propio JWT (STATELESS).
 *  - CSRF se desactiva porque no hay formularios ni cookies de sesion.
 *  - El catalogo publico (productos y categorias) se puede leer sin iniciar sesion.
 *  - El resto se protege por rol, tanto aqui como con @PreAuthorize en cada controlador.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtFilter jwtFilter;
    private final UsuarioDetallesService usuarioDetallesService;
    private final ObjectMapper objectMapper;
    private final String origenesPermitidos;

    public SecurityConfig(JwtFilter jwtFilter,
                           UsuarioDetallesService usuarioDetallesService,
                           ObjectMapper objectMapper,
                           @Value("${awsdcraft.cors.origenes}") String origenesPermitidos) {
        this.jwtFilter = jwtFilter;
        this.usuarioDetallesService = usuarioDetallesService;
        this.objectMapper = objectMapper;
        this.origenesPermitidos = origenesPermitidos;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt: las contrasenas nunca se guardan en texto plano.
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager() {
        // Compara la contrasena recibida con el hash BCrypt guardado para ese correo.
        DaoAuthenticationProvider proveedor = new DaoAuthenticationProvider(passwordEncoder());
        proveedor.setUserDetailsService(usuarioDetallesService);
        return new ProviderManager(proveedor);
    }

    /** Permite que el frontend de Vite (otro origen) consuma la API desde el navegador. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuracion = new CorsConfiguration();
        configuracion.setAllowedOrigins(Arrays.stream(origenesPermitidos.split(",")).map(String::trim).toList());
        configuracion.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuracion.setAllowedHeaders(List.of("*"));
        configuracion.setExposedHeaders(List.of("Authorization"));
        configuracion.setAllowCredentials(true);
        configuracion.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/**", configuracion);
        return fuente;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rutas -> rutas
                        // Documentacion de la API (Swagger).
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**")
                        .permitAll()
                        // Autenticacion: login, registro y renovacion de token.
                        .requestMatchers("/api/v1/auth/login", "/api/v1/auth/registro",
                                "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll()
                        // Stock critico, reportes y usuarios son exclusivos del administrador.
                        // Va antes que el catalogo publico porque /productos/criticos tambien
                        // calza con el patron /productos/* y gana la primera regla que coincide.
                        .requestMatchers("/api/v1/productos/criticos", "/api/v1/reportes/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/usuarios/**").hasRole("ADMIN")
                        // Crear, editar y eliminar productos y categorias, y cambiar o borrar
                        // boletas: solo el administrador. Se revisa aqui, antes de llegar al
                        // controlador, para que otro rol reciba 403 sin que se validen sus datos.
                        .requestMatchers(HttpMethod.POST, "/api/v1/productos", "/api/v1/categorias").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/productos/**", "/api/v1/categorias/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/productos/**", "/api/v1/categorias/**",
                                "/api/v1/boletas/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/boletas/**").hasRole("ADMIN")
                        // Catalogo publico: cualquiera puede mirar la tienda.
                        .requestMatchers(HttpMethod.GET, "/api/v1/productos", "/api/v1/productos/*",
                                "/api/v1/categorias", "/api/v1/categorias/**").permitAll()
                        // El checkout funciona tambien para invitados.
                        .requestMatchers(HttpMethod.POST, "/api/v1/boletas").permitAll()
                        // Todo lo demas exige sesion iniciada; el rol lo afina @PreAuthorize.
                        .anyRequest().authenticated())
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint((peticion, respuesta, ex) ->
                                escribirError(respuesta, HttpStatus.UNAUTHORIZED, "No autenticado",
                                        "Debes iniciar sesión para acceder a este recurso.",
                                        peticion.getRequestURI()))
                        .accessDeniedHandler((peticion, respuesta, ex) ->
                                escribirError(respuesta, HttpStatus.FORBIDDEN, "Acceso denegado",
                                        "No tienes permisos para realizar esta acción.",
                                        peticion.getRequestURI())))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /** Devuelve los errores de seguridad con el mismo formato JSON que el resto de la API. */
    private void escribirError(jakarta.servlet.http.HttpServletResponse respuesta, HttpStatus estado,
                               String error, String mensaje, String ruta) throws java.io.IOException {
        respuesta.setStatus(estado.value());
        respuesta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        respuesta.setCharacterEncoding("UTF-8");
        // Se reutiliza el ObjectMapper de Spring para que las fechas salgan con el mismo
        // formato ISO que en el resto de las respuestas de la API.
        objectMapper.writeValue(respuesta.getOutputStream(),
                ErrorResponse.de(estado.value(), error, mensaje, ruta));
    }
}
