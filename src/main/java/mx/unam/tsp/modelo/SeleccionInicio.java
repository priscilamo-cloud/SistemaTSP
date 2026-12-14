package mx.unam.tsp.modelo;

import java.util.Objects;
import java.util.Random;

/** Elección explícita del origen: no se confunde el índice visible con un centinela aleatorio. */
public record SeleccionInicio(Modo modo, int numeroVisible) {
    public enum Modo { MANUAL, ALEATORIO, ALEATORIO_ELEGIDO }

    public SeleccionInicio {
        Objects.requireNonNull(modo, "Modo de inicio requerido");
        if (modo == Modo.MANUAL && numeroVisible < 1) {
            throw new IllegalArgumentException("La ciudad manual debe ser mayor o igual a 1");
        }
        if (modo == Modo.ALEATORIO && numeroVisible != 0) {
            throw new IllegalArgumentException("Para inicio aleatorio el número visible debe ser 0");
        }
        if (modo == Modo.ALEATORIO_ELEGIDO && numeroVisible < 1) {
            throw new IllegalArgumentException("La ciudad aleatoria elegida debe ser mayor o igual a 1");
        }
    }

    public static SeleccionInicio manual(int numeroVisible) {
        return new SeleccionInicio(Modo.MANUAL, numeroVisible);
    }

    public static SeleccionInicio aleatorio() {
        return new SeleccionInicio(Modo.ALEATORIO, 0);
    }

    /**
     * La interfaz gráfica elige un nuevo origen en cada clic (con un RNG independiente)
     * y lo fija aquí para que el resultado y su reporte sean reproducibles.
     */
    public static SeleccionInicio aleatorioElegido(int numeroVisible) {
        return new SeleccionInicio(Modo.ALEATORIO_ELEGIDO, numeroVisible);
    }

    /** Devuelve índice interno 0..N-1. */
    public int resolver(int numeroCiudades, Random generador) {
        Objects.requireNonNull(generador, "Generador aleatorio requerido");
        if (numeroCiudades < 1) {
            throw new IllegalArgumentException("El dataset debe contener ciudades");
        }
        if (modo == Modo.ALEATORIO) {
            return generador.nextInt(numeroCiudades);
        }
        if (numeroVisible > numeroCiudades) {
            throw new IllegalArgumentException("Ciudad inicial fuera de rango: 1.." + numeroCiudades);
        }
        return numeroVisible - 1;
    }
}
