package mx.unam.tsp.modelo;

import java.util.Objects;

/** Parámetros de Ant System; invariantes comprobadas antes de ejecutar. */
public record ConfiguracionACO(
        int hormigas, int iteraciones, double alfa, double beta,
        double rho, double q, long semilla, SeleccionInicio inicio) {

    public ConfiguracionACO {
        if (hormigas < 1 || hormigas > 10_000) {
            throw new IllegalArgumentException("Hormigas fuera del rango 1..10000");
        }
        if (iteraciones < 1 || iteraciones > 1_000_000) {
            throw new IllegalArgumentException("Iteraciones fuera del rango 1..1000000");
        }
        if (!Double.isFinite(alfa) || alfa < 0 || alfa > 100) {
            throw new IllegalArgumentException("Alfa debe ser finito y estar entre 0 y 100");
        }
        if (!Double.isFinite(beta) || beta < 0 || beta > 100) {
            throw new IllegalArgumentException("Beta debe ser finito y estar entre 0 y 100");
        }
        if (!Double.isFinite(rho) || rho <= 0 || rho > 1) {
            throw new IllegalArgumentException("Rho debe estar en (0, 1]");
        }
        if (!Double.isFinite(q) || q <= 0 || q > 1e12) {
            throw new IllegalArgumentException("Q debe ser positivo y no mayor que 1e12");
        }
        Objects.requireNonNull(inicio, "SeleccionInicio requerido");
    }

    /** Valores iniciales para experimentación; no se consideran óptimos. */
    public static ConfiguracionACO predeterminada(SeleccionInicio inicio) {
        return new ConfiguracionACO(50, 500, 1.0, 5.0, 0.5, 100.0, 42L, inicio);
    }
}
