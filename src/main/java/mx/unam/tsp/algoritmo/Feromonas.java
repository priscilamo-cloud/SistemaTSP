package mx.unam.tsp.algoritmo;

import java.util.Objects;

/** Matriz de feromonas simétrica, con cotas únicamente para proteger la aritmética. */
final class Feromonas {
    private static final double MINIMO_ABSOLUTO = 1e-15;
    private static final double MAXIMO_ABSOLUTO = 1e12;
    private final double minimo;
    private final double[][] valores;

    Feromonas(int numeroCiudades, double inicial) {
        if (numeroCiudades < 1 || !Double.isFinite(inicial) || inicial <= 0) {
            throw new IllegalArgumentException("Dimensión o feromona inicial inválida");
        }
        this.valores = new double[numeroCiudades][numeroCiudades];
        this.minimo = Math.max(MINIMO_ABSOLUTO, Math.min(1e-6, inicial * 1e-9));
        for (int i = 0; i < numeroCiudades; i++) {
            for (int j = i + 1; j < numeroCiudades; j++) {
                valores[i][j] = inicial;
                valores[j][i] = inicial;
            }
        }
    }

    double obtener(int i, int j) { return valores[i][j]; }

    static double acotarInicial(double sugerida) {
        if (!(sugerida > 0)) return 1.0;
        return Math.min(MAXIMO_ABSOLUTO, Math.max(MINIMO_ABSOLUTO, sugerida));
    }

    /** Delta contiene aportes de todas las hormigas de la iteración (Ant System). */
    void actualizar(double rho, double[][] delta) {
        Objects.requireNonNull(delta, "Depósito requerido");
        for (int i = 0; i < valores.length; i++) {
            for (int j = i + 1; j < valores.length; j++) {
                double nuevo = (1.0 - rho) * valores[i][j] + delta[i][j];
                if (!Double.isFinite(nuevo)) nuevo = MAXIMO_ABSOLUTO;
                nuevo = Math.max(minimo, Math.min(MAXIMO_ABSOLUTO, nuevo));
                valores[i][j] = nuevo;
                valores[j][i] = nuevo;
            }
        }
    }

    /** Agrega Q/L por paso recorrido. Con L=0 no existe depósito definido; se omite. */
    static void depositar(double[][] delta, int[] tour, double longitud, double q) {
        if (!(longitud > 0)) return;
        double aporte = q / longitud;
        if (!Double.isFinite(aporte)) aporte = MAXIMO_ABSOLUTO;
        for (int k = 0; k + 1 < tour.length; k++) {
            int a = tour[k];
            int b = tour[k + 1];
            if (a == b) continue;
            delta[a][b] = Math.min(MAXIMO_ABSOLUTO, delta[a][b] + aporte);
            delta[b][a] = delta[a][b];
        }
    }
}
