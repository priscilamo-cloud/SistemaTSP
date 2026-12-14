package mx.unam.tsp.algoritmo;

import mx.unam.tsp.datos.MatrizDistancias;
import java.util.Objects;

/** Comprueba visitas únicas, cierre y costo del tour, incluido el regreso al origen. */
public final class ValidadorRuta {
    private ValidadorRuta() { }

    public static double validarYCalcular(int[] ruta, int origen, MatrizDistancias distancias) {
        Objects.requireNonNull(ruta, "Ruta requerida");
        Objects.requireNonNull(distancias, "Matriz requerida");
        int n = distancias.cantidad();
        if (origen < 0 || origen >= n || ruta.length != n + 1 || ruta[0] != origen
                || ruta[n] != origen) {
            throw new IllegalArgumentException("Ruta incompleta, ciudad inicial incorrecta o sin cierre");
        }
        boolean[] visitadas = new boolean[n];
        double total = 0;
        for (int k = 0; k < n; k++) {
            int ciudad = ruta[k];
            int siguiente = ruta[k + 1];
            if (ciudad < 0 || ciudad >= n || siguiente < 0 || siguiente >= n || visitadas[ciudad]) {
                throw new IllegalArgumentException("La ruta contiene un índice inválido o repetido");
            }
            visitadas[ciudad] = true;
            total += distancias.distancia(ciudad, siguiente);
            if (!Double.isFinite(total)) {
                throw new IllegalArgumentException("La distancia total excede el rango numérico");
            }
        }
        return total;
    }
}
