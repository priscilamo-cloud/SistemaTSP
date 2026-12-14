package mx.unam.tsp.exportacion;

import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.modelo.Ruta;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.SeleccionInicio;
import mx.unam.tsp.experimentos.AnalisisConvergencia;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Objects;

/** Reporte textual verificable de cada corrida, con creación exclusiva. */
public final class ExportadorReporte {
    private ExportadorReporte() { }

    public static void guardar(Path destino, ResultadoACO resultado) throws IOException {
        guardar(destino, resultado, true, null, null);
    }

    public static void guardar(Path destino, ResultadoACO resultado, boolean incluyeConvergencia) throws IOException {
        guardar(destino, resultado, incluyeConvergencia, null, null);
    }

    /** Archivo visual opcional: se declara solo cuando el PNG ha sido creado realmente. */
    public static void guardar(Path destino, ResultadoACO resultado, boolean incluyeConvergencia,
                               String archivoRuta, String archivoGrafica) throws IOException {
        Objects.requireNonNull(destino, "Destino requerido");
        Objects.requireNonNull(resultado, "Resultado requerido");
        ConfiguracionACO c = resultado.configuracion();
        AnalisisConvergencia a = AnalisisConvergencia.calcular(resultado);
        Ruta ruta = resultado.mejorRuta();
        double nn = resultado.referenciaVecinoMasCercano();
        double mejora = ruta != null && nn > 0 ? 100.0 * (nn - ruta.distanciaTotal()) / nn : 0.0;
        String texto = "REPORTE DEL PROBLEMA DEL VIAJERO (TSP)\n"
                + "Dataset: " + resultado.dataset() + "\n"
                + "Algoritmo: Ant System (ACO desde cero)\n"
                + String.format(Locale.ROOT, "Parametros: hormigas=%d, iteraciones=%d, alfa=%.6f, beta=%.6f, rho=%.6f, Q=%.6f%n",
                c.hormigas(), c.iteraciones(), c.alfa(), c.beta(), c.rho(), c.q())
                + "Semilla: " + c.semilla() + "\n"
                + "Ciudad inicial (indice 1..N): " + resultado.ciudadInicialVisible() + "\n"
                + "Seleccion del origen: " + switch (c.inicio().modo()) {
                    case MANUAL -> "manual";
                    case ALEATORIO -> "aleatorio reproducible con semilla";
                    case ALEATORIO_ELEGIDO -> "aleatorio por ejecucion (GUI)";
                } + "\n"
                + "Estado: " + resultado.estado() + "\n"
                + "Iteraciones completas: " + resultado.iteracionesRealizadas() + "\n"
                + String.format(Locale.ROOT, "Vecino mas cercano: %.12f unidades XY%n", nn)
                + (ruta == null ? "Sin ruta completa disponible\n"
                : String.format(Locale.ROOT, "Distancia total: %.12f unidades XY%nMejora respecto a vecino mas cercano: %.6f%%%n",
                ruta.distanciaTotal(), mejora) + "Mejor ruta (indices visibles, cerrada): " + ruta.secuenciaVisible() + "\n")
                + "Ultima mejora en iteracion: " + a.ultimaMejora() + "\n"
                + "Iteraciones sin mejora al final: " + a.iteracionesSinMejoraFinal() + "\n"
                + "Tiempo ejecucion: " + resultado.tiempoTotalMs() + " ms\n"
                + (incluyeConvergencia
                    ? "Datos para grafica de convergencia: convergencia.csv\n"
                    : "Datos para grafica de convergencia: no exportados en este lote\n")
                + "Representacion visual de la ruta: "
                + (archivoRuta == null ? "no exportada" : archivoRuta) + "\n"
                + "Grafica de convergencia (PNG): "
                + (archivoGrafica == null ? "no exportada" : archivoGrafica) + "\n"
                + "Aviso: heuristica; no garantiza recorrido optimo.\n";
        Path absoluto = destino.toAbsolutePath();
        if (absoluto.getParent() != null) Files.createDirectories(absoluto.getParent());
        Files.writeString(absoluto, texto, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
    }
}
