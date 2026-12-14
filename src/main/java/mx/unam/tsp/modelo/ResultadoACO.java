package mx.unam.tsp.modelo;

import java.util.List;
import java.util.Objects;

/** Resultado de una corrida. Si se cancela antes de la primera iteración, mejorRuta puede ser null. */
public record ResultadoACO(String dataset, ConfiguracionACO configuracion,
                           int ciudadInicialVisible, Ruta mejorRuta,
                           double referenciaVecinoMasCercano, List<RegistroIteracion> historial,
                           Estado estado, long tiempoTotalMs) {
    public enum Estado { COMPLETADO, CANCELADO }

    public ResultadoACO {
        if (dataset == null || dataset.isBlank() || ciudadInicialVisible < 1
                || !Double.isFinite(referenciaVecinoMasCercano) || referenciaVecinoMasCercano < 0
                || tiempoTotalMs < 0) {
            throw new IllegalArgumentException("Metadatos del resultado inválidos");
        }
        Objects.requireNonNull(configuracion, "Configuración requerida");
        Objects.requireNonNull(estado, "Estado requerido");
        historial = List.copyOf(historial);
        if (estado == Estado.COMPLETADO && (mejorRuta == null
                || historial.size() != configuracion.iteraciones())) {
            throw new IllegalArgumentException("Una ejecución completada debe tener ruta e historial completos");
        }
        if ((mejorRuta == null) != historial.isEmpty()) {
            throw new IllegalArgumentException("Ruta e historial deben existir juntos");
        }
    }

    public boolean tieneRuta() { return mejorRuta != null; }
    public int iteracionesRealizadas() { return historial.size(); }
}
