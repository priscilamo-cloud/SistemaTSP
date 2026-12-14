package mx.unam.tsp;

import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.datos.DatosInvalidosException;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.datos.MatrizDistancias;
import mx.unam.tsp.modelo.Ciudad;
import mx.unam.tsp.modelo.Dataset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CargaDatosTest {
    @TempDir Path temporal;

    @Test
    void cargaLosTresDatasets() throws IOException {
        for (CatalogoDatasets tipo : CatalogoDatasets.values()) {
            Dataset dataset = LectorCoordenadas.cargar(Path.of("datos"), tipo);
            assertEquals(tipo.cantidadEsperada(), dataset.cantidad());
            assertEquals(0, dataset.ciudades().get(0).indice());
            assertEquals(tipo.cantidadEsperada(), new MatrizDistancias(dataset).cantidad());
        }
    }

    @Test
    void distanciaEuclidianaYSimetria() {
        Dataset dataset = new Dataset("prueba", List.of(new Ciudad(0,0,0), new Ciudad(1,3,4)));
        MatrizDistancias m = new MatrizDistancias(dataset);
        assertEquals(5, m.distancia(0,1), 1e-12);
        assertEquals(m.distancia(1,0),m.distancia(0,1),1e-12);
        assertEquals(0,m.distancia(0,0));
    }

    @Test
    void leeComentariosNegativosYDecimales() throws IOException {
        Path p = temporal.resolve("prueba.txt");
        Files.writeString(p, "# comentario\n\n-2.5  3.5\n 0 -1\n");
        Dataset dataset = LectorCoordenadas.leer(p,"prueba",2);
        assertEquals(-2.5, dataset.ciudadPorNumero(1).x());
        assertEquals(-1, dataset.ciudadPorNumero(2).y());
    }

    @Test
    void rechazaRegistrosFaltantesYExtras() throws IOException {
        Path p = temporal.resolve("prueba.txt");
        Files.writeString(p, "1 2\n");
        assertThrows(DatosInvalidosException.class, () -> LectorCoordenadas.leer(p,"prueba",2));
        Files.writeString(p, "1 2\n3 4\n");
        assertThrows(DatosInvalidosException.class, () -> LectorCoordenadas.leer(p,"prueba",1));
    }

    @Test
    void rechazaCoordenadasInvalidasConLinea() throws IOException {
        Path p = temporal.resolve("prueba.txt");
        for (String registro : List.of("1 2 3", "a 2", "NaN 4", "Infinity 9")) {
            Files.writeString(p, "# comentario\n" + registro + "\n");
            DatosInvalidosException ex = assertThrows(DatosInvalidosException.class,
                    () -> LectorCoordenadas.leer(p, "prueba", 1));
            assertTrue(ex.getMessage().contains("línea 2"));
        }
    }

    @Test
    void archivoInexistente() {
        assertThrows(DatosInvalidosException.class,
                () -> LectorCoordenadas.leer(temporal.resolve("no-existe.txt"), "X", 1));
    }

    @Test
    void indicesYCiudadesCoincidentes() {
        Dataset ds = new Dataset("coincidentes", List.of(new Ciudad(0,2,2),new Ciudad(1,2,2)));
        assertEquals(0, new MatrizDistancias(ds).distancia(0,1));
        assertEquals(1, ds.ciudadPorNumero(2).indice());
        assertThrows(IllegalArgumentException.class, () -> ds.ciudadPorNumero(0));
        assertThrows(IllegalArgumentException.class, () -> ds.ciudadPorNumero(3));
    }
}
