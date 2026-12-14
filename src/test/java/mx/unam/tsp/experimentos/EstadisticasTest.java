package mx.unam.tsp.experimentos;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EstadisticasTest {
    @Test void mediaMedianaDesviacionMuestral() {
        Estadisticas e = Estadisticas.calcular(new double[]{1, 2, 3});
        assertEquals(3, e.cantidad());
        assertEquals(1.0, e.minimo(), 1e-12);
        assertEquals(3.0, e.maximo(), 1e-12);
        assertEquals(2.0, e.media(), 1e-12);
        assertEquals(2.0, e.mediana(), 1e-12);
        assertEquals(1.0, e.desviacionMuestral(), 1e-12);
    }
    @Test void sinVarianzaParaUnaSolaSemilla() {
        assertEquals(0.0, Estadisticas.calcular(new double[]{7}).desviacionMuestral());
    }
    @Test void rechazaDatosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> Estadisticas.calcular(new double[]{}));
        assertThrows(IllegalArgumentException.class, () -> Estadisticas.calcular(new double[]{Double.NaN}));
    }
}
