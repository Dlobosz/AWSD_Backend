package cl.awsdcraft.backend.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import cl.awsdcraft.backend.servicio.ValidadorRun;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias de las reglas del dominio: no necesitan levantar Spring ni la base de datos,
 * por lo que se ejecutan en milisegundos y documentan el comportamiento esperado.
 */
@DisplayName("Reglas del dominio")
class ReglasDelDominioTest {

    @Nested
    @DisplayName("Precio y stock del producto")
    class ProductoTest {

        private Producto producto(int precio, int descuento, int stock, int stockCritico) {
            Producto producto = new Producto();
            producto.setPrecio(precio);
            producto.setDescuento(descuento);
            producto.setStock(stock);
            producto.setStockCritico(stockCritico);
            return producto;
        }

        @Test
        @DisplayName("sin descuento el precio final es el precio de lista")
        void precioSinDescuento() {
            assertThat(producto(49990, 0, 10, 3).precioFinal()).isEqualTo(49990);
        }

        @Test
        @DisplayName("con descuento se aplica el porcentaje y se redondea")
        void precioConDescuento() {
            assertThat(producto(50000, 20, 10, 3).precioFinal()).isEqualTo(40000);
            assertThat(producto(27990, 15, 10, 3).precioFinal()).isEqualTo(23792);
        }

        @Test
        @DisplayName("el stock es critico cuando llega al minimo o baja de el")
        void stockCritico() {
            assertThat(producto(1000, 0, 2, 3).enStockCritico()).isTrue();
            assertThat(producto(1000, 0, 3, 3).enStockCritico()).isTrue();
            assertThat(producto(1000, 0, 4, 3).enStockCritico()).isFalse();
        }

        @Test
        @DisplayName("descontar y reponer stock modifican las unidades disponibles")
        void movimientosDeStock() {
            Producto producto = producto(1000, 0, 10, 3);

            assertThat(producto.hayStockPara(10)).isTrue();
            assertThat(producto.hayStockPara(11)).isFalse();

            producto.descontarStock(4);
            assertThat(producto.getStock()).isEqualTo(6);

            producto.reponerStock(4);
            assertThat(producto.getStock()).isEqualTo(10);
        }
    }

    @Nested
    @DisplayName("Transiciones de estado de la boleta")
    class EstadoBoletaTest {

        @Test
        @DisplayName("una boleta pagada puede enviarse o anularse")
        void desdePagada() {
            assertThat(EstadoBoleta.PAGADA.puedeCambiarA(EstadoBoleta.ENVIADA)).isTrue();
            assertThat(EstadoBoleta.PAGADA.puedeCambiarA(EstadoBoleta.ANULADA)).isTrue();
            assertThat(EstadoBoleta.PAGADA.puedeCambiarA(EstadoBoleta.RECHAZADA)).isFalse();
        }

        @Test
        @DisplayName("una boleta enviada solo puede anularse")
        void desdeEnviada() {
            assertThat(EstadoBoleta.ENVIADA.siguientes()).containsExactly(EstadoBoleta.ANULADA);
        }

        @Test
        @DisplayName("rechazada y anulada son estados finales")
        void estadosFinales() {
            assertThat(EstadoBoleta.RECHAZADA.esFinal()).isTrue();
            assertThat(EstadoBoleta.ANULADA.esFinal()).isTrue();
            assertThat(EstadoBoleta.PAGADA.esFinal()).isFalse();
        }
    }

    @Nested
    @DisplayName("Total de la boleta")
    class TotalTest {

        @Test
        @DisplayName("el total es la suma de los subtotales de cada linea")
        void calculaElTotal() {
            Producto teclado = new Producto();
            teclado.setNombre("Teclado TKL");
            teclado.setPrecio(50000);
            teclado.setDescuento(10);

            Producto cable = new Producto();
            cable.setNombre("Cable USB-C");
            cable.setPrecio(9990);
            cable.setDescuento(0);

            Boleta boleta = new Boleta();
            boleta.agregarDetalle(new DetalleBoleta(teclado, 2));
            boleta.agregarDetalle(new DetalleBoleta(cable, 1));
            boleta.calcularTotal();

            // 45000 * 2 + 9990 = 99990
            assertThat(boleta.getTotal()).isEqualTo(99990);
        }
    }

    @Nested
    @DisplayName("Validacion del RUN chileno")
    class RunTest {

        @Test
        @DisplayName("acepta RUN con digito verificador correcto")
        void runValido() {
            assertThat(ValidadorRun.esValido("190110222")).isTrue();
            assertThat(ValidadorRun.esValido("156789038")).isTrue();
            assertThat(ValidadorRun.esValido("178234560")).isTrue();
        }

        @Test
        @DisplayName("rechaza digito verificador incorrecto, formato con puntos o campos vacios")
        void runInvalido() {
            assertThat(ValidadorRun.esValido("190110229")).isFalse();
            assertThat(ValidadorRun.esValido("19.011.022-2")).isFalse();
            assertThat(ValidadorRun.esValido("")).isFalse();
            assertThat(ValidadorRun.esValido(null)).isFalse();
        }
    }
}
