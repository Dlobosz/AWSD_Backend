package cl.awsdcraft.backend.dto;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo de /auth/refresh y /auth/logout. */
public class TokenRequest {

    @NotBlank(message = "Falta el refresh token.")
    private String refreshToken;

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
