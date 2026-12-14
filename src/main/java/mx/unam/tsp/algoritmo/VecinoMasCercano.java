package mx.unam.tsp.algoritmo;

import mx.unam.tsp.datos.MatrizDistancias;
import mx.unam.tsp.modelo.Ruta;
import java.util.Objects;

/** Heurística determinista, empleada solo como referencia e inicialización de feromonas. */
public final class VecinoMasCercano {
    private VecinoMasCercano() { }

    public static Ruta construir(MatrizDistancias distancias, int origen) {
        Objects.requireNonNull(distancias, "Matriz requerida");
        int n = distancias.cantidad();
        if (origen < 0 || origen >= n) throw new IllegalArgumentException("Origen fuera de rango");
        boolean[] visitadas = new boolean[n];
        int[] recorrido = new int[n + 1];
        int actual = origen;
        visitadas[actual] = true;
        recorrido[0] = actual;
        for (int k = 1; k < n; k++) {
            int siguiente = -1;
            double mejor = Double.POSITIVE_INFINITY;
            for (int candidata = 0; candidata < n; candidata++) {
                if (!visitadas[candidata] && distancias.distancia(actual, candidata) < mejor) {
                    mejor = distancias.distancia(actual, candidata);
                    siguiente = candidata;
                }
            }
            if (siguiente < 0) throw new IllegalStateException("No se encontró una ciudad no visitada");
            recorrido[k] = siguiente;
            visitadas[siguiente] = true;
            actual = siguiente;
        }
        recorrido[n] = origen;
        return new Ruta(recorrido, ValidadorRuta.validarYCalcular(recorrido, origen, distancias));
    }
}
