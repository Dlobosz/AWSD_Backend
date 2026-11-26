package cl.awsdcraft.backend.dto;

/**
 * Respuesta de login, registro y refresh.
 *
 * @param accessToken  JWT de corta duracion que viaja en la cabecera Authorization
 * @param refreshToken token para pedir un nuevo access token sin volver a escribir la contrasena
 * @param tipo         esquema de autenticacion ("Bearer")
 * @param expiraEn     duracion del access token en segundos
 * @param usuario      datos del usuario autenticado
 */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tipo,
        long expiraEn,
        UsuarioDTO usuario) {

    public static AuthResponse de(String accessToken, String refreshToken, long expiraEn, UsuarioDTO usuario) {
        return new AuthResponse(accessToken, refreshToken, "Bearer", expiraEn, usuario);
    }
}
