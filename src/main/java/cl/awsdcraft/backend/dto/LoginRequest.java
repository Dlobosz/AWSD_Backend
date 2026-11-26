package cl.awsdcraft.backend.dto;

import jakarta.validation.constraints.NotBlank;

/** Credenciales de inicio de sesion. */
public class LoginRequest {

    @NotBlank(message = "Ingresa tu correo.")
    private String correo;

    @NotBlank(message = "Ingresa tu contraseña.")
    private String password;

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
