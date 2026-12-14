package mx.unam.tsp.algoritmo;

import mx.unam.tsp.datos.MatrizDistancias;
import java.util.Objects;
import java.util.Random;

/** Regla de transición de ACO en espacio logarítmico, estable frente a pesos diminutos. */
final class SelectorProbabilistico {
    private static final double DISTANCIA_MINIMA = 1e-12;
    private SelectorProbabilistico() { }

    /** Se precalcula una vez por iteración: α ln(tau_ij) - β ln(max(d_ij, epsilon)). */
    static void actualizarLogPesos(double[][] destino, Feromonas feromonas,
                                  MatrizDistancias distancias, double alfa, double beta) {
        int n = distancias.cantidad();
        for (int i = 0; i < n; i++) {
            destino[i][i] = Double.NEGATIVE_INFINITY;
            for (int j = i + 1; j < n; j++) {
                double log = alfa * Math.log(feromonas.obtener(i, j))
                        - beta * Math.log(Math.max(DISTANCIA_MINIMA, distancias.distancia(i, j)));
                if (!Double.isFinite(log)) {
                    throw new IllegalStateException("Peso de transición no finito para " + i + " -> " + j);
                }
                destino[i][j] = log;
                destino[j][i] = log;
            }
        }
    }

    /** Reutiliza un buffer por hormiga. La normalización evita overflow de exp(logPeso). */
    static int elegir(int actual, boolean[] visitadas, double[][] logPesos,
                      Random generador, double[] trabajo) {
        Objects.requireNonNull(generador, "Generador requerido");
        int n = visitadas.length;
        double maximo = Double.NEGATIVE_INFINITY;
        int restantes = 0;
        for (int j = 0; j < n; j++) {
            if (!visitadas[j]) {
                restantes++;
                maximo = Math.max(maximo, logPesos[actual][j]);
            }
        }
        if (restantes == 0) throw new IllegalStateException("No hay ciudades disponibles");
        double suma = 0;
        if (Double.isFinite(maximo)) {
            for (int j = 0; j < n; j++) {
                trabajo[j] = visitadas[j] ? 0 : Math.exp(logPesos[actual][j] - maximo);
                suma += trabajo[j];
            }
        }
        if (!(suma > 0) || !Double.isFinite(suma)) {
            int elegida = generador.nextInt(restantes);
            for (int j = 0; j < n; j++) {
                if (!visitadas[j] && elegida-- == 0) return j;
            }
            throw new IllegalStateException("No se pudo seleccionar ciudad no visitada");
        }
        double umbral = generador.nextDouble() * suma;
        double acumulado = 0;
        int ultima = -1;
        for (int j = 0; j < n; j++) {
            if (!visitadas[j]) {
                ultima = j;
                acumulado += trabajo[j];
                if (umbral < acumulado) return j;
            }
        }
        return ultima;
    }

    /** Distribución útil para pruebas matemáticas, sin consumir aleatoriedad. */
    static double[] probabilidades(int actual, boolean[] visitadas, double[][] logPesos) {
        int n = visitadas.length;
        double[] pesos = new double[n];
        double maximo = Double.NEGATIVE_INFINITY;
        int restantes = 0;
        for (int j = 0; j < n; j++) {
            if (!visitadas[j]) {
                restantes++;
                maximo = Math.max(maximo, logPesos[actual][j]);
            }
        }
        if (restantes == 0) throw new IllegalArgumentException("No hay destinos disponibles");
        double suma = 0;
        if (Double.isFinite(maximo)) {
            for (int j = 0; j < n; j++) {
                if (!visitadas[j]) {
                    pesos[j] = Math.exp(logPesos[actual][j] - maximo);
                    suma += pesos[j];
                }
            }
        }
        if (!(suma > 0) || !Double.isFinite(suma)) {
            for (int j = 0; j < n; j++) if (!visitadas[j]) pesos[j] = 1.0 / restantes;
        } else {
            for (int j = 0; j < n; j++) pesos[j] /= suma;
        }
        return pesos;
    }
}
