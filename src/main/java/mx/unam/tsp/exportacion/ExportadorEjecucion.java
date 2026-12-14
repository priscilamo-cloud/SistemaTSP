package mx.unam.tsp.exportacion;

import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.ResultadoACO;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** Guarda el resultado y cuatro evidencias concordantes en un directorio único por ejecución. */
public final class ExportadorEjecucion {
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_");
    private ExportadorEjecucion() { }

    public static Path guardar(Path raiz, Dataset dataset, ResultadoACO resultado) throws IOException {
        Objects.requireNonNull(dataset, "Dataset requerido");
        Objects.requireNonNull(resultado, "Resultado requerido");
        if (!dataset.nombre().equals(resultado.dataset())) {
            throw new IllegalArgumentException("Dataset y resultado no corresponden a la misma ejecución");
        }
        if (!resultado.tieneRuta() || resultado.historial().isEmpty()) {
            throw new IllegalArgumentException("No hay ruta ni convergencia completas para guardar");
        }
        Path directorioBase = raiz.resolve(dataset.nombre());
        Files.createDirectories(directorioBase);
        Path carpeta = Files.createTempDirectory(directorioBase, LocalDateTime.now().format(FORMATO));
        ExportadorConvergencia.guardar(carpeta.resolve("convergencia.csv"), resultado);
        ExportadorImagenes.ruta(carpeta.resolve("ruta.png"), dataset, resultado);
        ExportadorImagenes.convergencia(carpeta.resolve("convergencia.png"), resultado);
        ExportadorReporte.guardar(carpeta.resolve("reporte_tsp.txt"), resultado,
                true, "ruta.png", "convergencia.png");
        return carpeta;
    }
}
