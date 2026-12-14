package mx.unam.tsp.algoritmo;

import mx.unam.tsp.datos.MatrizDistancias;
import java.util.Objects;

/** Enumeración exhaustiva limitada a <=10 ciudades, EXCLUSIVAMENTE como oráculo de pruebas. */
public final class EnumeradorExacto {
    private EnumeradorExacto() { }

    public static double distanciaOptima(MatrizDistancias distancias, int origen) {
        Objects.requireNonNull(distancias);
        int n = distancias.cantidad();
        if (n < 1 || n > 10 || origen < 0 || origen >= n)
            throw new IllegalArgumentException("Enumeración exacta limitada a 1..10 ciudades");
        boolean[] visitadas = new boolean[n];
        visitadas[origen] = true;
        return recorrer(distancias, origen, origen, 1, visitadas, 0.0, Double.POSITIVE_INFINITY);
    }

    private static double recorrer(MatrizDistancias d, int origen, int actual,
                                  int cantidad, boolean[] visitadas, double acumulado, double mejor) {
        if (cantidad == d.cantidad()) {
            return Math.min(mejor, acumulado + d.distancia(actual, origen));
        }
        for (int siguiente = 0; siguiente < d.cantidad(); siguiente++) {
            if (visitadas[siguiente]) continue;
            double candidato = acumulado + d.distancia(actual, siguiente);
            if (candidato >= mejor) continue; // poda válida para distancias no negativas
            visitadas[siguiente] = true;
            mejor = recorrer(d, origen, siguiente, cantidad + 1, visitadas, candidato, mejor);
            visitadas[siguiente] = false;
        }
        return mejor;
    }
}
