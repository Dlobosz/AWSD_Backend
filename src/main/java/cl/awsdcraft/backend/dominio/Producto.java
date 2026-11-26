package cl.awsdcraft.backend.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Producto del catalogo. Pertenece a una categoria (relacion muchos a uno). */
@Entity
@Table(name = "producto")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    /** Precio de lista en pesos chilenos (sin decimales). */
    @Column(nullable = false)
    private Integer precio;

    @Column(nullable = false)
    private Integer stock;

    /** Umbral bajo el cual el producto se considera en stock critico. */
    @Column(name = "stock_critico", nullable = false)
    private Integer stockCritico;

    /** Descuento vigente, de 0 a 90 por ciento. */
    @Column(nullable = false)
    private Integer descuento = 0;

    @Column(name = "tipo_switch", length = 60)
    private String tipoSwitch;

    @Column(length = 500)
    private String descripcion;

    @Column(length = 120)
    private String imagen;

    @Column(nullable = false)
    private Boolean destacado = false;

    public Producto() {
    }

    /** Precio que efectivamente paga el cliente, ya aplicado el descuento. */
    public int precioFinal() {
        if (descuento == null || descuento <= 0) {
            return precio;
        }
        return (int) Math.round(precio * (100 - descuento) / 100.0);
    }

    /** true cuando el stock disponible esta en el minimo definido o por debajo. */
    public boolean enStockCritico() {
        return stock <= stockCritico;
    }

    public boolean hayStockPara(int cantidad) {
        return stock >= cantidad;
    }

    public void descontarStock(int cantidad) {
        this.stock = this.stock - cantidad;
    }

    public void reponerStock(int cantidad) {
        this.stock = this.stock + cantidad;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public Integer getPrecio() {
        return precio;
    }

    public void setPrecio(Integer precio) {
        this.precio = precio;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Integer getStockCritico() {
        return stockCritico;
    }

    public void setStockCritico(Integer stockCritico) {
        this.stockCritico = stockCritico;
    }

    public Integer getDescuento() {
        return descuento;
    }

    public void setDescuento(Integer descuento) {
        this.descuento = descuento == null ? 0 : descuento;
    }

    public String getTipoSwitch() {
        return tipoSwitch;
    }

    public void setTipoSwitch(String tipoSwitch) {
        this.tipoSwitch = tipoSwitch;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }

    public Boolean getDestacado() {
        return destacado;
    }

    public void setDestacado(Boolean destacado) {
        this.destacado = destacado != null && destacado;
    }
}
