package mx.unam.tsp.cli;

import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.datos.MatrizDistancias;
import mx.unam.tsp.modelo.Dataset;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

/** Diagnóstico de la Fase 1. Todavía no resuelve TSP. */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        Path directorio = args.length > 0 ? Path.of(args[0]) : Path.of("datos");
        boolean errores = false;
        System.out.println("SISTEMA TSP — FASE 1: CARGA Y DISTANCIAS");
        System.out.println("Directorio: " + directorio.toAbsolutePath());
        for (CatalogoDatasets tipo : CatalogoDatasets.values()) {
            try {
                Dataset dataset = LectorCoordenadas.cargar(directorio, tipo);
                MatrizDistancias matriz = new MatrizDistancias(dataset);
                System.out.printf(Locale.ROOT,
                        "%s: %d ciudades; d(1,2)=%.6f; d(1,1)=%.1f; matriz %dx%d%n",
                        dataset.nombre(), dataset.cantidad(), matriz.distancia(0, 1),
                        matriz.distancia(0, 0), matriz.cantidad(), matriz.cantidad());
            } catch (IOException | IllegalArgumentException ex) {
                System.err.println("ERROR en " + tipo.name() + ": " + ex.getMessage());
                errores = true;
            }
        }
        if (errores) {
            System.exit(1);
        }
        System.out.println("Los tres datasets se cargaron correctamente.");
    }
}
