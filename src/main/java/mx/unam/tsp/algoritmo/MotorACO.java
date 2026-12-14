package mx.unam.tsp.algoritmo;

import mx.unam.tsp.datos.MatrizDistancias;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.RegistroIteracion;
import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.modelo.Ruta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Ant System (AS) simétrico implementado desde cero.
 * Cada hormiga construye un ciclo completo y todas aportan Q/L a las feromonas.
 * El algoritmo no depende de JavaFX ni utiliza una biblioteca externa de optimización.
 */
public final class MotorACO {
    private MotorACO() { }

    public static ResultadoACO ejecutar(Dataset dataset, ConfiguracionACO config) {
        return ejecutar(dataset, config, () -> false, registro -> { });
    }

    /**
     * @param cancelar consultado antes y durante las hormigas; no lanza error si se cancela temprano
     * @param progreso notifica exclusivamente iteraciones completas (apto para conectar con Task)
     */
    public static ResultadoACO ejecutar(Dataset dataset, ConfiguracionACO config,
                                         BooleanSupplier cancelar, Consumer<RegistroIteracion> progreso) {
        Objects.requireNonNull(dataset, "Dataset requerido");
        Objects.requireNonNull(config, "Configuración requerida");
        Objects.requireNonNull(cancelar, "Consulta de cancelación requerida");
        Objects.requireNonNull(progreso, "Listener de progreso requerido");

        long inicioNanos = System.nanoTime();
        MatrizDistancias distancias = new MatrizDistancias(dataset);
        final int n = dataset.cantidad();
        Random generador = new Random(config.semilla());
        int inicio = config.inicio().resolver(n, generador);
        Ruta vecino = VecinoMasCercano.construir(distancias, inicio);

        double sugerida = vecino.distanciaTotal() > 0
                ? config.hormigas() / vecino.distanciaTotal() : 1.0;
        double tau0 = Feromonas.acotarInicial(sugerida);
        Feromonas feromonas = new Feromonas(n, tau0);
        double[][] logPesos = new double[n][n];
        List<RegistroIteracion> historial = new ArrayList<>(config.iteraciones());
        Ruta mejorGlobal = null;
        double mejorCostoGlobal = Double.POSITIVE_INFINITY;

        for (int iteracion = 1; iteracion <= config.iteraciones(); iteracion++) {
            if (cancelar.getAsBoolean()) {
                return resultado(dataset, config, inicio, vecino, mejorGlobal,
                        historial, ResultadoACO.Estado.CANCELADO, inicioNanos);
            }
            SelectorProbabilistico.actualizarLogPesos(logPesos, feromonas, distancias,
                    config.alfa(), config.beta());
            // Los depósitos no se aplican si se cancela a mitad de iteración.
            double[][] depositos = new double[n][n];
            double mejorCostoIteracion = Double.POSITIVE_INFINITY;
            Ruta mejorRutaIteracion = null;

            for (int h = 0; h < config.hormigas(); h++) {
                if (cancelar.getAsBoolean()) {
                    return resultado(dataset, config, inicio, vecino, mejorGlobal,
                            historial, ResultadoACO.Estado.CANCELADO, inicioNanos);
                }
                int[] recorrido = construirHormiga(n, inicio, logPesos, generador, cancelar);
                if (recorrido == null) {
                    return resultado(dataset, config, inicio, vecino, mejorGlobal,
                            historial, ResultadoACO.Estado.CANCELADO, inicioNanos);
                }
                double costo = ValidadorRuta.validarYCalcular(recorrido, inicio, distancias);
                Feromonas.depositar(depositos, recorrido, costo, config.q());
                if (costo < mejorCostoIteracion) {
                    mejorCostoIteracion = costo;
                    mejorRutaIteracion = new Ruta(recorrido, costo);
                }
            }
            if (cancelar.getAsBoolean()) {
                return resultado(dataset, config, inicio, vecino, mejorGlobal,
                        historial, ResultadoACO.Estado.CANCELADO, inicioNanos);
            }
            feromonas.actualizar(config.rho(), depositos);
            if (mejorCostoIteracion < mejorCostoGlobal) {
                mejorCostoGlobal = mejorCostoIteracion;
                mejorGlobal = mejorRutaIteracion;
            }
            RegistroIteracion registro = new RegistroIteracion(iteracion, mejorCostoIteracion,
                    mejorCostoGlobal, transcurridoMs(inicioNanos));
            historial.add(registro);
            progreso.accept(registro);
        }
        return resultado(dataset, config, inicio, vecino, mejorGlobal,
                historial, ResultadoACO.Estado.COMPLETADO, inicioNanos);
    }

    private static int[] construirHormiga(int n, int origen, double[][] logPesos,
                                         Random generador, BooleanSupplier cancelar) {
        int[] tour = new int[n + 1];
        boolean[] visitadas = new boolean[n];
        double[] pesosTemporal = new double[n];
        tour[0] = origen;
        visitadas[origen] = true;
        int actual = origen;
        for (int k = 1; k < n; k++) {
            if (cancelar.getAsBoolean()) return null;
            int siguiente = SelectorProbabilistico.elegir(actual, visitadas, logPesos,
                    generador, pesosTemporal);
            tour[k] = siguiente;
            visitadas[siguiente] = true;
            actual = siguiente;
        }
        tour[n] = origen;
        return tour;
    }

    private static ResultadoACO resultado(Dataset dataset, ConfiguracionACO config, int origen,
                                         Ruta vecino, Ruta mejor, List<RegistroIteracion> historial,
                                         ResultadoACO.Estado estado, long inicioNanos) {
        return new ResultadoACO(dataset.nombre(), config, origen + 1, mejor,
                vecino.distanciaTotal(), historial, estado, transcurridoMs(inicioNanos));
    }

    private static long transcurridoMs(long inicioNanos) {
        return Math.max(0, (System.nanoTime() - inicioNanos) / 1_000_000);
    }
}
