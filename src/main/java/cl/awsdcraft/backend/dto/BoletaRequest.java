package cl.awsdcraft.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Datos del checkout: cliente, despacho, medio de pago y productos comprados. */
public class BoletaRequest {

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

    @NotBlank(message = "Ingresa la dirección de entrega.")
    @Size(max = 300, message = "La dirección no puede superar los 300 caracteres.")
    @Pattern(regexp = "^(?=.*\\d).{5,}$",
            message = "Ingresa la calle y el número (mínimo 5 caracteres).")
    private String calle;

    @Pattern(regexp = "^$|^(?=.*\\d).{1,10}$",
            message = "El departamento o casa debe incluir un número (máx. 10 caracteres).")
    private String departamento;

    @NotBlank(message = "Selecciona una región.")
    @Size(max = 100, message = "La región no puede superar los 100 caracteres.")
    private String region;

    @NotBlank(message = "Selecciona una comuna.")
    @Size(max = 100, message = "La comuna no puede superar los 100 caracteres.")
    private String comuna;

    @Size(max = 300, message = "Las indicaciones no pueden superar los 300 caracteres.")
    private String indicaciones;

    /**
     * Medio de pago simulado: los mismos valores del selector del checkout.
     * "rechazada" es la tarjeta de prueba que deja la boleta RECHAZADA.
     */
    @NotBlank(message = "Selecciona un medio de pago.")
    @Pattern(regexp = "credito|debito|rechazada",
            message = "Medio de pago no válido: usa credito, debito o rechazada.")
    private String metodoPago;

    @NotEmpty(message = "El carrito está vacío.")
    @Valid
    private List<ItemOrdenRequest> items;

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

    public String getCalle() {
        return calle;
    }

    public void setCalle(String calle) {
        this.calle = calle;
    }

    public String getDepartamento() {
        return departamento;
    }

    public void setDepartamento(String departamento) {
        this.departamento = departamento;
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

    public String getIndicaciones() {
        return indicaciones;
    }

    public void setIndicaciones(String indicaciones) {
        this.indicaciones = indicaciones;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public List<ItemOrdenRequest> getItems() {
        return items;
    }

    public void setItems(List<ItemOrdenRequest> items) {
        this.items = items;
    }
}
