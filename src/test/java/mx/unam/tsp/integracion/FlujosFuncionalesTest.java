package mx.unam.tsp.integracion;

import mx.unam.tsp.algoritmo.MotorACO;
import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.exportacion.ExportadorEjecucion;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.modelo.SeleccionInicio;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de flujo sobre el mismo motor usado por JavaFX (no simulan clics). */
class FlujosFuncionalesTest {
    private static Dataset datos() throws Exception {
        return LectorCoordenadas.cargar(Path.of("datos"), CatalogoDatasets.WG59);
    }
    private static ConfiguracionACO config(SeleccionInicio inicio) {
        return new ConfiguracionACO(7, 12, 1, 3, 0.2, 100, 42, inicio);
    }

    @Test void inicioAleatorioSeRegistraYEsReproducible() throws Exception {
        Dataset dataset = datos();
        ConfiguracionACO cfg = config(SeleccionInicio.aleatorio());
        ResultadoACO uno = MotorACO.ejecutar(dataset, cfg);
        ResultadoACO dos = MotorACO.ejecutar(dataset, cfg);
        assertTrue(uno.ciudadInicialVisible() >= 1 && uno.ciudadInicialVisible() <= dataset.cantidad());
        assertEquals(uno.ciudadInicialVisible(), dos.ciudadInicialVisible());
        assertArrayEquals(uno.mejorRuta().indices(), dos.mejorRuta().indices());
        assertEquals(uno.ciudadInicialVisible() - 1, uno.mejorRuta().indices()[0]);
        Path carpeta = ExportadorEjecucion.guardar(Files.createTempDirectory("tsp-aleatorio-"),dataset,uno);
        assertTrue(Files.readString(carpeta.resolve("reporte_tsp.txt"))
                .contains("Ciudad inicial (indice 1..N): " + uno.ciudadInicialVisible()));
    }

    @Test void cancelacionInmediataNoCreaRutaNiArchivo() throws Exception {
        Dataset dataset = datos();
        ResultadoACO cancelado = MotorACO.ejecutar(dataset,config(SeleccionInicio.manual(1)),
                () -> true,registro -> fail("No debe completar iteración"));
        assertEquals(ResultadoACO.Estado.CANCELADO,cancelado.estado());
        assertFalse(cancelado.tieneRuta());
        assertTrue(cancelado.historial().isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> ExportadorEjecucion.guardar(Files.createTempDirectory("tsp-noexport-"),dataset,cancelado));
    }

    @Test void cancelarDespuesDeDosIteracionesPermiteGuardarParcial() throws Exception {
        Dataset dataset = datos();
        AtomicBoolean detener = new AtomicBoolean(false);
        ResultadoACO parcial = MotorACO.ejecutar(dataset,config(SeleccionInicio.manual(5)),
                detener::get,r -> { if (r.iteracion() == 2) detener.set(true); });
        assertEquals(ResultadoACO.Estado.CANCELADO,parcial.estado());
        assertEquals(2,parcial.iteracionesRealizadas());
        assertEquals(5,parcial.ciudadInicialVisible());
        assertEquals(5 - 1,parcial.mejorRuta().indices()[0]);
        Path carpeta = ExportadorEjecucion.guardar(Files.createTempDirectory("tsp-parcial-"),dataset,parcial);
        assertEquals(3, Files.readAllLines(carpeta.resolve("convergencia.csv")).size());
        assertTrue(Files.readString(carpeta.resolve("reporte_tsp.txt")).contains("Estado: CANCELADO"));
        assertTrue(Files.size(carpeta.resolve("ruta.png")) > 0);
        assertTrue(Files.size(carpeta.resolve("convergencia.png")) > 0);
    }

    @Test void exportacionDobleCreaDosCarpetasIndependientes() throws Exception {
        Dataset dataset=datos();
        ResultadoACO resultado=MotorACO.ejecutar(dataset,config(SeleccionInicio.manual(1)));
        Path raiz=Files.createTempDirectory("tsp-dos-exports-");
        Path una=ExportadorEjecucion.guardar(raiz,dataset,resultado);
        Path dos=ExportadorEjecucion.guardar(raiz,dataset,resultado);
        assertNotEquals(una,dos);
        for(Path carpeta : Arrays.asList(una,dos)) {
            assertTrue(Files.exists(carpeta.resolve("reporte_tsp.txt")));
            assertTrue(Files.exists(carpeta.resolve("convergencia.csv")));
            assertTrue(Files.exists(carpeta.resolve("ruta.png")));
            assertTrue(Files.exists(carpeta.resolve("convergencia.png")));
        }
    }
}
