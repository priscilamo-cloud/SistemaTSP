package mx.unam.tsp.modelo;

import java.util.List;
import java.util.Objects;

/** Conjunto de ciudades en el orden original del archivo. */
public record Dataset(String nombre, List<Ciudad> ciudades) {
    public Dataset {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del dataset es obligatorio");
        }
        Objects.requireNonNull(ciudades, "La lista de ciudades no puede ser nula");
        ciudades = List.copyOf(ciudades);
        if (ciudades.isEmpty()) {
            throw new IllegalArgumentException("El dataset debe contener al menos una ciudad");
        }
        for (int i = 0; i < ciudades.size(); i++) {
            if (ciudades.get(i).indice() != i) {
                throw new IllegalArgumentException("Índices de ciudades fuera de orden en posición " + (i + 1));
            }
        }
    }

    public int cantidad() {
        return ciudades.size();
    }

    public Ciudad ciudadPorNumero(int numeroVisible) {
        if (numeroVisible < 1 || numeroVisible > cantidad()) {
            throw new IllegalArgumentException("Número de ciudad fuera del rango 1.." + cantidad());
        }
        return ciudades.get(numeroVisible - 1);
    }
}
