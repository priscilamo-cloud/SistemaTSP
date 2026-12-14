package mx.unam.tsp.exportacion;

import mx.unam.tsp.modelo.RegistroIteracion;
import mx.unam.tsp.modelo.ResultadoACO;
import java.io.IOException;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Objects;

/** CSV independiente de JavaFX; se escribe con punto decimal y nunca sobrescribe. */
public final class ExportadorConvergencia {
    private ExportadorConvergencia() { }

    public static void guardar(Path archivo, ResultadoACO resultado) throws IOException {
        Objects.requireNonNull(archivo, "Archivo requerido");
        Objects.requireNonNull(resultado, "Resultado requerido");
        if (resultado.historial().isEmpty()) {
            throw new IllegalArgumentException("No hay iteraciones completas para exportar");
        }
        Path absoluto = archivo.toAbsolutePath();
        if (absoluto.getParent() != null) Files.createDirectories(absoluto.getParent());
        try (BufferedWriter escritor = Files.newBufferedWriter(absoluto, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            escritor.write("iteracion,mejor_iteracion,mejor_hasta_ahora,tiempo_acumulado_ms\n");
            for (RegistroIteracion r : resultado.historial()) {
                escritor.write(String.format(Locale.ROOT, "%d,%.12f,%.12f,%d%n",
                        r.iteracion(), r.mejorIteracion(), r.mejorHistorico(), r.tiempoAcumuladoMs()));
            }
        }
    }
}
