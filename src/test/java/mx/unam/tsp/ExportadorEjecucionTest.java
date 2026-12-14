package mx.unam.tsp;

import mx.unam.tsp.algoritmo.MotorACO;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.exportacion.ExportadorEjecucion;
import mx.unam.tsp.modelo.*;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ExportadorEjecucionTest {
    @Test void cuatroArchivosRealesSinSobrescribir() throws Exception {
        Dataset datos = LectorCoordenadas.cargar(Path.of("datos"), CatalogoDatasets.WG59);
        ConfiguracionACO c = new ConfiguracionACO(5, 8, 1, 2, 0.1, 100, 42,
                SeleccionInicio.manual(1));
        ResultadoACO resultado = MotorACO.ejecutar(datos,c);
        Path directorio = Files.createTempDirectory("tsp-export-test-");
        Path uno = ExportadorEjecucion.guardar(directorio,datos,resultado);
        Path dos = ExportadorEjecucion.guardar(directorio,datos,resultado);
        assertNotEquals(uno,dos);
        for(Path carpeta:new Path[]{uno,dos}) {
            assertTrue(Files.size(carpeta.resolve("reporte_tsp.txt"))>200);
            assertEquals(9,Files.readAllLines(carpeta.resolve("convergencia.csv")).size());
            assertNotNull(ImageIO.read(carpeta.resolve("ruta.png").toFile()));
            assertNotNull(ImageIO.read(carpeta.resolve("convergencia.png").toFile()));
            String reporte = Files.readString(carpeta.resolve("reporte_tsp.txt"));
            assertTrue(reporte.contains("Representacion visual de la ruta: ruta.png"));
            assertTrue(reporte.contains("Grafica de convergencia (PNG): convergencia.png"));
        }
    }

    @Test void rechazaDatasetAjeno() throws Exception {
        Dataset datos = LectorCoordenadas.cargar(Path.of("datos"), CatalogoDatasets.WG59);
        Dataset otro = LectorCoordenadas.cargar(Path.of("datos"), CatalogoDatasets.USCAP);
        ResultadoACO resultado = MotorACO.ejecutar(datos,new ConfiguracionACO(3,3,1,2,0.2,100,
                7,SeleccionInicio.manual(1)));
        assertThrows(IllegalArgumentException.class,
                () -> ExportadorEjecucion.guardar(Files.createTempDirectory("tsp-distinct-"),otro,resultado));
    }
}
