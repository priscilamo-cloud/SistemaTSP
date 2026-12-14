package mx.unam.tsp.modelo;

/** Nodo del TSP; el índice interno empieza en 0. */
public record Ciudad(int indice, double x, double y) {
    public Ciudad {
        if (indice < 0) {
            throw new IllegalArgumentException("El índice de ciudad debe ser >= 0");
        }
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Las coordenadas deben ser finitas");
        }
    }

    /** Índice para mostrar al usuario: 1..N. */
    public int numeroVisible() {
        return indice + 1;
    }
}
