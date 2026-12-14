package mx.unam.tsp.interfaz;

import mx.unam.tsp.modelo.SeleccionInicio;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParametrosFormularioTest {
    private static mx.unam.tsp.modelo.ConfiguracionACO obtener(boolean aleatorio, int ciudad, boolean igualN,
                                                                String h, String beta) {
        return ParametrosFormulario.interpretar(59, aleatorio, ciudad, igualN, h,
                "500", "1.0", beta, "0.5", "100", "42");
    }

    @Test void origenManualValido() {
        var c = obtener(false, 59, false, "50", "5");
        assertEquals(59, c.inicio().numeroVisible());
        assertEquals(SeleccionInicio.Modo.MANUAL, c.inicio().modo());
    }

    @Test void origenManualFueraDeRango() {
        assertThrows(IllegalArgumentException.class, () -> obtener(false, 0, false, "50", "5"));
        assertThrows(IllegalArgumentException.class, () -> obtener(false, 60, false, "50", "5"));
    }

    @Test void modoAleatorioIgnoraSpinner() {
        var c = obtener(true, 0, false, "50", "5");
        assertEquals(SeleccionInicio.Modo.ALEATORIO, c.inicio().modo());
    }

    @Test void hormigasIgualNNoLeeCampoManual() {
        assertEquals(59, obtener(false, 1, true, "valor-invalido", "5").hormigas());
    }

    @Test void rechazaEnterosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> obtener(false, 1, false, "xyz", "5"));
        assertThrows(IllegalArgumentException.class, () -> obtener(false, 1, false, "0", "5"));
    }

    @Test void rechazaBetaInvalido() {
        assertThrows(IllegalArgumentException.class, () -> obtener(false, 1, false, "50", "NaN"));
        assertThrows(IllegalArgumentException.class, () -> obtener(false, 1, false, "50", "infinito"));
    }

    @Test void aceptaConfiguracionCompleta() {
        var c = obtener(false, 1, false, "50", "2");
        assertEquals(50, c.hormigas());
        assertEquals(500, c.iteraciones());
        assertEquals(2.0, c.beta());
        assertEquals(42L, c.semilla());
    }
}
