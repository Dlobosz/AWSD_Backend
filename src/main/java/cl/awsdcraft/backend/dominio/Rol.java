package cl.awsdcraft.backend.dominio;

/**
 * Roles del sistema. Spring Security trabaja con la autoridad "ROLE_" + nombre,
 * por ejemplo el rol ADMIN se traduce a la autoridad ROLE_ADMIN.
 */
public enum Rol {

    /** Acceso total al sistema. */
    ADMIN("Administrador"),

    /** Solo puede ver la lista y el detalle de productos y de ordenes. */
    VENDEDOR("Vendedor"),

    /** Solo puede acceder a la tienda y a sus propias compras. */
    CLIENTE("Cliente");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String autoridad() {
        return "ROLE_" + name();
    }
}
