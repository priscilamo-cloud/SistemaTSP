package mx.unam.tsp.experimentos;

import mx.unam.tsp.modelo.RegistroIteracion;
import mx.unam.tsp.modelo.ResultadoACO;
import java.util.List;
import java.util.Objects;

/** Medidas descriptivas de estancamiento a partir de iteraciones completas. */
public record AnalisisConvergencia(int primeraMejora, int ultimaMejora,
                                  int iteracionesSinMejoraFinal, int cantidadMejoras) {
    public static AnalisisConvergencia calcular(ResultadoACO resultado) {
        Objects.requireNonNull(resultado, "Resultado requerido");
        List<RegistroIteracion> historial = resultado.historial();
        if (historial.isEmpty()) return new AnalisisConvergencia(0, 0, 0, 0);
        int primera = 1;
        int ultima = 1;
        int cantidad = 1;
        double anterior = historial.getFirst().mejorHistorico();
        for (int i = 1; i < historial.size(); i++) {
            RegistroIteracion r = historial.get(i);
            if (r.mejorHistorico() < anterior) {
                cantidad++;
                ultima = r.iteracion();
            }
            anterior = r.mejorHistorico();
        }
        return new AnalisisConvergencia(primera, ultima,
                historial.getLast().iteracion() - ultima, cantidad);
    }
}
