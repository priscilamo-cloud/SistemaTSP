package mx.unam.tsp.modelo;

import java.util.Arrays;
import java.util.Objects;

/** Ciclo cerrado inmutable, representado mediante N+1 índices internos. */
public final class Ruta {
    private final int[] indices;
    private final double distanciaTotal;

    public Ruta(int[] indices, double distanciaTotal) {
        Objects.requireNonNull(indices, "Índices requeridos");
        if (indices.length < 2 || indices[0] != indices[indices.length - 1]) {
            throw new IllegalArgumentException("La ruta debe cerrar en su ciudad inicial");
        }
        if (!Double.isFinite(distanciaTotal) || distanciaTotal < 0) {
            throw new IllegalArgumentException("La distancia total debe ser finita y no negativa");
        }
        this.indices = indices.clone();
        this.distanciaTotal = distanciaTotal;
    }

    public int[] indices() { return indices.clone(); }
    public double distanciaTotal() { return distanciaTotal; }
    public int cantidadCiudades() { return indices.length - 1; }

    public String secuenciaVisible() {
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < indices.length; i++) {
            if (i > 0) texto.append(" -> ");
            texto.append(indices[i] + 1);
        }
        return texto.toString();
    }

    @Override public String toString() {
        return Arrays.toString(indices) + " (" + distanciaTotal + ")";
    }
}
