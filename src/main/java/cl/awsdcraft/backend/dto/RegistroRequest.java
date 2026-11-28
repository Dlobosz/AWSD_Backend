package cl.awsdcraft.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Registro publico de un cliente. A diferencia de UsuarioRequest, aqui la contrasena
 * es obligatoria y el rol no se puede elegir: siempre se crea como CLIENTE.
 */
public class RegistroRequest {

    @NotBlank(message = "Ingresa el RUN.")
    @Pattern(regexp = "^[0-9]{6,8}[0-9kK]$", message = "RUN inválido, sin puntos ni guion.")
    private String run;

    @NotBlank(message = "Ingresa tu nombre.")
    @Size(max = 50, message = "El nombre no puede superar los 50 caracteres.")
    @Pattern(regexp = "^\\s*\\p{L}[\\p{L}' -]*\\p{L}\\s*$",
            message = "El nombre debe tener al menos 2 letras y no puede incluir números.")
    private String nombre;

    @NotBlank(message = "Ingresa tus apellidos.")
    @Size(max = 100, message = "Los apellidos no pueden superar los 100 caracteres.")
    @Pattern(regexp = "^\\s*\\p{L}[\\p{L}' -]*\\p{L}\\s*$",
            message = "Los apellidos deben tener al menos 2 letras y no pueden incluir números.")
    private String apellidos;

    @NotBlank(message = "Ingresa tu correo.")
    @Pattern(regexp = "^[A-Za-z0-9._%+-]{3,}@(duoc[.]cl|profesor[.]duoc[.]cl|gmail[.]com)$",
            flags = Pattern.Flag.CASE_INSENSITIVE,
            message = "Usa un correo @duoc.cl, @profesor.duoc.cl o @gmail.com, con al menos 3 caracteres antes de la @.")
    private String correo;

    @NotBlank(message = "Ingresa una contraseña.")
    @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres.")
    private String password;

    private LocalDate fechaNacimiento;

    @Size(max = 100, message = "La región no puede superar los 100 caracteres.")
    private String region;

    @Size(max = 100, message = "La comuna no puede superar los 100 caracteres.")
    private String comuna;

    @Size(max = 300, message = "La dirección no puede superar los 300 caracteres.")
    @Pattern(regexp = "^$|^(?=.*\\d).{5,}$",
            message = "La dirección debe tener al menos 5 caracteres e incluir el número.")
    private String direccion;

    public String getRun() {
        return run;
    }

    public void setRun(String run) {
        this.run = run;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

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

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getComuna() {
        return comuna;
    }

    public void setComuna(String comuna) {
        this.comuna = comuna;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }
}
