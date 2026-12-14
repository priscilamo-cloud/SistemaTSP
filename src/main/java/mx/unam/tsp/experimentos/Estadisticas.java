package mx.unam.tsp.experimentos;

import java.util.Arrays;
import java.util.Objects;

/** Estadísticos descriptivos de costos de varias semillas. Sin dependencia de JavaFX. */
public record Estadisticas(int cantidad, double minimo, double maximo, double media,
                           double mediana, double desviacionMuestral) {
    public Estadisticas {
        if (cantidad < 1 || !Double.isFinite(minimo) || !Double.isFinite(maximo)
                || !Double.isFinite(media) || !Double.isFinite(mediana)
                || !Double.isFinite(desviacionMuestral) || desviacionMuestral < 0) {
            throw new IllegalArgumentException("Estadísticas no válidas");
        }
    }

    public static Estadisticas calcular(double[] valores) {
        Objects.requireNonNull(valores, "Valores necesarios");
        if (valores.length == 0) throw new IllegalArgumentException("Se requiere al menos una muestra");
        double[] ordenados = valores.clone();
        for (double valor : ordenados) {
            if (!Double.isFinite(valor) || valor < 0) {
                throw new IllegalArgumentException("Los costos deben ser finitos y no negativos");
            }
        }
        Arrays.sort(ordenados);
        double suma = 0;
        for (double valor : valores) suma += valor;
        double media = suma / valores.length;
        double mediana = (valores.length % 2 == 1)
                ? ordenados[valores.length / 2]
                : (ordenados[valores.length / 2 - 1] / 2.0 + ordenados[valores.length / 2] / 2.0);
        double sumaCuadrados = 0;
        for (double valor : valores) {
            double delta = valor - media;
            sumaCuadrados += delta * delta;
        }
        double sd = valores.length < 2 ? 0 : Math.sqrt(sumaCuadrados / (valores.length - 1));
        return new Estadisticas(valores.length, ordenados[0], ordenados[ordenados.length - 1],
                media, mediana, sd);
    }
}
