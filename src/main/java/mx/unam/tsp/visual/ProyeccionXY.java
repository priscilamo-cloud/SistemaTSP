package mx.unam.tsp.visual;

import mx.unam.tsp.modelo.Ciudad;
import mx.unam.tsp.modelo.Dataset;

/** Proyección proporcional del plano XY, compartida entre JavaFX y las exportaciones PNG. */
public final class ProyeccionXY {
    private final double centroX, centroY, escala, anchura, altura;

    public ProyeccionXY(Dataset dataset, double anchura, double altura, double margen,
                        double zoom, double desplazamientoX, double desplazamientoY) {
        if (anchura <= 0 || altura <= 0 || margen < 0 || zoom <= 0) {
            throw new IllegalArgumentException("Dimensiones de plano inválidas");
        }
        double xMin = Double.POSITIVE_INFINITY, xMax = Double.NEGATIVE_INFINITY;
        double yMin = Double.POSITIVE_INFINITY, yMax = Double.NEGATIVE_INFINITY;
        for (Ciudad ciudad : dataset.ciudades()) {
            xMin = Math.min(xMin, ciudad.x());
            xMax = Math.max(xMax, ciudad.x());
            yMin = Math.min(yMin, ciudad.y());
            yMax = Math.max(yMax, ciudad.y());
        }
        centroX = xMin + (xMax - xMin) / 2.0;
        centroY = yMin + (yMax - yMin) / 2.0;
        double anchoUtil = Math.max(1, anchura - 2 * margen);
        double altoUtil = Math.max(1, altura - 2 * margen);
        escala = Math.min(anchoUtil / Math.max(xMax - xMin, 1e-9),
                altoUtil / Math.max(yMax - yMin, 1e-9)) * zoom;
        this.anchura = anchura + 2 * desplazamientoX;
        this.altura = altura + 2 * desplazamientoY;
    }

    public double x(Ciudad ciudad) {
        return anchura / 2.0 + (ciudad.x() - centroX) * escala;
    }

    public double y(Ciudad ciudad) {
        return altura / 2.0 - (ciudad.y() - centroY) * escala;
    }
}
