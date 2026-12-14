package mx.unam.tsp.interfaz;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/**
 * Selecciona el origen para la GUI independientemente de la semilla del motor ACO.
 * Si hay más de una ciudad, evita repetir el mismo origen en dos selecciones
 * consecutivas del mismo dataset. No modifica el generador interno de ACO.
 */
public final class SeleccionadorOrigenAleatorio {
    private final Random generador;
    private final Map<String, Integer> ultimoPorDataset = new HashMap<>();

    public SeleccionadorOrigenAleatorio() {
        this(new Random());
    }

    /** Constructor inyectable para pruebas deterministas. */
    public SeleccionadorOrigenAleatorio(Random generador) {
        this.generador = Objects.requireNonNull(generador, "Generador requerido");
    }

    /** @return número visible de ciudad, entre 1 y cantidad. */
    public synchronized int elegir(String nombreDataset, int cantidad) {
        Objects.requireNonNull(nombreDataset, "Dataset requerido");
        if (nombreDataset.isBlank()) throw new IllegalArgumentException("Nombre de dataset vacío");
        if (cantidad < 1) throw new IllegalArgumentException("El dataset debe tener ciudades");
        Integer anterior = ultimoPorDataset.get(nombreDataset);
        int elegido;
        if (cantidad == 1) {
            elegido = 1;
        } else if (anterior != null && anterior >= 1 && anterior <= cantidad) {
            // Extrae uniformemente una ciudad entre todas excepto la anterior.
            int candidato = 1 + generador.nextInt(cantidad - 1);
            elegido = candidato >= anterior ? candidato + 1 : candidato;
        } else {
            elegido = 1 + generador.nextInt(cantidad);
        }
        ultimoPorDataset.put(nombreDataset, elegido);
        return elegido;
    }
}
