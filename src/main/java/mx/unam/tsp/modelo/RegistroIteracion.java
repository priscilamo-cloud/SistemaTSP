package mx.unam.tsp.modelo;

/** Mejor recorrido de esta iteración y mejor histórico de la ejecución. */
public record RegistroIteracion(int iteracion, double mejorIteracion,
                                double mejorHistorico, long tiempoAcumuladoMs) {
    public RegistroIteracion {
        if (iteracion < 1 || !Double.isFinite(mejorIteracion) || mejorIteracion < 0
                || !Double.isFinite(mejorHistorico) || mejorHistorico < 0
                || mejorHistorico > mejorIteracion || tiempoAcumuladoMs < 0) {
            throw new IllegalArgumentException("Registro de iteración inválido");
        }
    }
}
