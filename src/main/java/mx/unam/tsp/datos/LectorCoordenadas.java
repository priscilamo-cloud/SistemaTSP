package mx.unam.tsp.datos;

import mx.unam.tsp.modelo.Ciudad;
import mx.unam.tsp.modelo.Dataset;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Lector de coordenadas originales CITIES. No reordena ni transforma registros. */
public final class LectorCoordenadas {
    private LectorCoordenadas() {}

    public static Dataset cargar(Path directorio, CatalogoDatasets tipo) throws IOException {
        Objects.requireNonNull(directorio, "El directorio no puede ser nulo");
        Objects.requireNonNull(tipo, "El tipo de dataset no puede ser nulo");
        return leer(directorio.resolve(tipo.archivo()), tipo.name(), tipo.cantidadEsperada());
    }

    /** También permite archivos de prueba con una cantidad esperada explícita. */
    public static Dataset leer(Path archivo, String nombre, int cantidadEsperada) throws IOException {
        Objects.requireNonNull(archivo, "El archivo no puede ser nulo");
        if (cantidadEsperada < 1) {
            throw new IllegalArgumentException("La cantidad esperada debe ser positiva");
        }
        List<Ciudad> ciudades = new ArrayList<>();
        try (BufferedReader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            String linea;
            int numeroLinea = 0;
            while ((linea = lector.readLine()) != null) {
                numeroLinea++;
                String texto = linea.trim();
                if (texto.isEmpty() || texto.startsWith("#")) {
                    continue;
                }
                String[] columnas = texto.split("\\s+");
                if (columnas.length != 2) {
                    throw error(archivo, numeroLinea, "se esperaban exactamente dos coordenadas XY");
                }
                final double x;
                final double y;
                try {
                    x = Double.parseDouble(columnas[0]);
                    y = Double.parseDouble(columnas[1]);
                } catch (NumberFormatException ex) {
                    throw new DatosInvalidosException(descripcion(archivo, numeroLinea, "coordenada no numérica"), ex);
                }
                if (!Double.isFinite(x) || !Double.isFinite(y)) {
                    throw error(archivo, numeroLinea, "coordenadas no finitas (NaN o infinito)");
                }
                if (ciudades.size() >= cantidadEsperada) {
                    throw error(archivo, numeroLinea, "hay más de " + cantidadEsperada + " registros");
                }
                ciudades.add(new Ciudad(ciudades.size(), x, y));
            }
        } catch (java.nio.file.NoSuchFileException ex) {
            throw new DatosInvalidosException("No existe el archivo: " + archivo.toAbsolutePath(), ex);
        }
        if (ciudades.size() != cantidadEsperada) {
            throw new DatosInvalidosException("Archivo " + archivo + ": se esperaban "
                    + cantidadEsperada + " ciudades, se encontraron " + ciudades.size());
        }
        return new Dataset(nombre, ciudades);
    }

    private static DatosInvalidosException error(Path archivo, int numeroLinea, String detalle) {
        return new DatosInvalidosException(descripcion(archivo, numeroLinea, detalle));
    }

    private static String descripcion(Path archivo, int numeroLinea, String detalle) {
        return "Archivo " + archivo + ", línea " + numeroLinea + ": " + detalle;
    }
}
