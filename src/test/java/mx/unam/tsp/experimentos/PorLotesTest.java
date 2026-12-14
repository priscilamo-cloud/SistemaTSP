package mx.unam.tsp.experimentos;

import mx.unam.tsp.cli.PorLotes;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PorLotesTest {
    @Test void parametrosPersonalizables() {
        PorLotes.Opciones p = PorLotes.parsear(new String[]{
                "--dataset","WG59,USCAP", "--hormigas","igual,50", "--iteraciones","20",
                "--alfa","1", "--beta","2,5", "--rho","0.1,0.5",
                "--q","100", "--semillas","42,43", "--inicio","1"});
        assertEquals(32, p.total());
    }
    @Test void rechazaLotesDemasiadoGrandes() {
        assertThrows(IllegalArgumentException.class, () -> PorLotes.parsear(new String[]{
                "--dataset","todos", "--hormigas","50,igual", "--alfa","1,2",
                "--beta","2,3,4", "--rho","0.1,0.3,0.5", "--q","10,100", "--semillas","42,43,44"}));
    }
    @Test void noSobrescribeYConservaLaConsistencia() throws Exception {
        Path base = Files.createTempDirectory("tsp-lotes-junit-");
        String[] opciones = {"--dataset","WG59", "--hormigas","5", "--iteraciones","5",
                "--semillas","42,43", "--beta","2", "--rho","0.1", "--curvas","si",
                "--datos",Path.of("datos").toAbsolutePath().toString(),
                "--salida",base.toString()};
        PorLotes.Opciones config = PorLotes.parsear(opciones);
        Path primero = PorLotes.ejecutar(config);
        Path segundo = PorLotes.ejecutar(config);
        assertNotEquals(primero, segundo);
        for (Path lote : List.of(primero, segundo)) {
            assertFalse(Files.exists(lote.resolve("LOTE_INCOMPLETO.txt")));
            assertEquals(3, Files.readAllLines(lote.resolve("corridas.csv")).size());
            assertEquals(2, Files.readAllLines(lote.resolve("resumen.csv")).size());
            for (String fila : Files.readAllLines(lote.resolve("corridas.csv")).subList(1,3)) {
                String[] columnas = fila.split(",");
                double distancia = Double.parseDouble(columnas[9]);
                Path detalle = lote.resolve(columnas[17]);
                assertEquals(6, Files.readAllLines(detalle.resolve("convergencia.csv")).size());
                String[] ultima = Files.readAllLines(detalle.resolve("convergencia.csv")).getLast().split(",");
                assertEquals(distancia, Double.parseDouble(ultima[2]), 1e-9);
                assertTrue(Files.readString(detalle.resolve("reporte_tsp.txt"), StandardCharsets.UTF_8)
                        .contains("Distancia total: "));
            }
        }
    }
}
