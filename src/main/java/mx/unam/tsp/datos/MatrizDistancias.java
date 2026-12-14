package mx.unam.tsp.datos;

import mx.unam.tsp.modelo.Ciudad;
import mx.unam.tsp.modelo.Dataset;
import java.util.Objects;

/** Matriz euclidiana simétrica con acceso O(1) y sin exposición mutable. */
public final class MatrizDistancias {
    private final double[][] valores;

    public MatrizDistancias(Dataset dataset) {
        Objects.requireNonNull(dataset, "Dataset requerido");
        int n = dataset.cantidad();
        valores = new double[n][n];
        for (int i = 0; i < n; i++) {
            Ciudad origen = dataset.ciudades().get(i);
            for (int j = i + 1; j < n; j++) {
                Ciudad destino = dataset.ciudades().get(j);
                double distancia = Math.hypot(origen.x() - destino.x(), origen.y() - destino.y());
                if (!Double.isFinite(distancia)) {
                    throw new IllegalArgumentException("Distancia no finita entre ciudades "
                            + (i + 1) + " y " + (j + 1));
                }
                valores[i][j] = distancia;
                valores[j][i] = distancia;
            }
        }
    }

    public int cantidad() {
        return valores.length;
    }

    /** Ambos índices internos usan rango 0..N-1. */
    public double distancia(int origen, int destino) {
        return valores[origen][destino];
    }
}
