package mx.unam.tsp.interfaz;

import mx.unam.tsp.algoritmo.MotorACO;
import mx.unam.tsp.exportacion.ExportadorReporte;
import mx.unam.tsp.modelo.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class SeleccionadorOrigenAleatorioTest {
    @Test void cambiaElOrigenEnCadaNuevaEjecucionParaUnMismoDataset() {
        var selector = new SeleccionadorOrigenAleatorio(new Random(42));
        int anterior = selector.elegir("WG59", 59);
        assertTrue(anterior >= 1 && anterior <= 59);
        for (int i = 0; i < 200; i++) {
            int nuevo = selector.elegir("WG59", 59);
            assertTrue(nuevo >= 1 && nuevo <= 59);
            assertNotEquals(anterior, nuevo, "El origen no debe repetirse consecutivamente");
            anterior = nuevo;
        }
    }

    @Test void mantieneContadoresIndependientesPorDataset() {
        var selector = new SeleccionadorOrigenAleatorio(new Random(7));
        int a = selector.elegir("USCAP", 50);
        int b = selector.elegir("SGB128", 128);
        assertTrue(b >= 1 && b <= 128);
        assertNotEquals(a, selector.elegir("USCAP", 50));
    }

    @Test void manejaUnaCiudadYRechazaConfiguracionesInvalidas() {
        var selector = new SeleccionadorOrigenAleatorio(new Random(3));
        assertEquals(1, selector.elegir("UNO", 1));
        assertEquals(1, selector.elegir("UNO", 1));
        assertThrows(IllegalArgumentException.class, () -> selector.elegir("UNO", 0));
        assertThrows(IllegalArgumentException.class, () -> selector.elegir("", 5));
    }

    @Test void reportaOrigenAleatorioFijadoYSigueSiendoReproducible() {
        Dataset cuadrado = new Dataset("cuadrado", List.of(new Ciudad(0,0,0),
                new Ciudad(1,1,0), new Ciudad(2,1,1), new Ciudad(3,0,1)));
        SeleccionInicio elegido = SeleccionInicio.aleatorioElegido(3);
        assertEquals(SeleccionInicio.Modo.ALEATORIO_ELEGIDO, elegido.modo());
        assertEquals(2, elegido.resolver(4, new Random(42)));
        assertThrows(IllegalArgumentException.class, () -> elegido.resolver(2, new Random(42)));
        assertThrows(IllegalArgumentException.class, () -> SeleccionInicio.aleatorioElegido(0));
        ConfiguracionACO c = new ConfiguracionACO(10, 15, 1, 3, .2, 100, 42, elegido);
        ResultadoACO uno = MotorACO.ejecutar(cuadrado, c);
        ResultadoACO dos = MotorACO.ejecutar(cuadrado, c);
        assertEquals(3, uno.ciudadInicialVisible());
        assertArrayEquals(uno.mejorRuta().indices(), dos.mejorRuta().indices());
        assertEquals(uno.mejorRuta().distanciaTotal(), dos.mejorRuta().distanciaTotal());

        // La ejecución aleatoria ya resuelta se puede repetir seleccionando
        // manualmente esa misma ciudad y manteniendo la semilla ACO.
        ConfiguracionACO manual = new ConfiguracionACO(10, 15, 1, 3, .2, 100, 42,
                SeleccionInicio.manual(3));
        ResultadoACO reproducida = MotorACO.ejecutar(cuadrado, manual);
        assertArrayEquals(uno.mejorRuta().indices(), reproducida.mejorRuta().indices());
    }

    @Test void reporteRegistraQueLaCiudadFueElegidaAlAzar() throws Exception {
        Dataset cuadrado = new Dataset("cuadrado", List.of(new Ciudad(0,0,0),
                new Ciudad(1,1,0), new Ciudad(2,1,1), new Ciudad(3,0,1)));
        ConfiguracionACO c = new ConfiguracionACO(10, 15, 1, 3, .2, 100, 42,
                SeleccionInicio.aleatorioElegido(2));
        ResultadoACO r = MotorACO.ejecutar(cuadrado, c);
        Path archivo = Files.createTempFile("reporte-tsp-origen-", ".txt");
        Files.delete(archivo); // ExportadorReporte usa CREATE_NEW.
        try {
            ExportadorReporte.guardar(archivo, r);
            String contenido = Files.readString(archivo);
            assertTrue(contenido.contains("Ciudad inicial (indice 1..N): 2"));
            assertTrue(contenido.contains("Seleccion del origen: aleatorio por ejecucion (GUI)"));
            assertTrue(contenido.contains("Semilla: 42"));
        } finally {
            Files.deleteIfExists(archivo);
        }
    }
}
