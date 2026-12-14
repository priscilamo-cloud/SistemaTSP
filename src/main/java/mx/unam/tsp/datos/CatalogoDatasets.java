package mx.unam.tsp.datos;

import java.util.Locale;

/** Archivo y número esperado de puntos de cada instancia solicitada por el profesor. */
public enum CatalogoDatasets {
    WG59("wg59_xy.txt", 59),
    USCAP("uscap_xy.txt", 50),
    SGB128("sgb128_xy.txt", 128);

    private final String archivo;
    private final int cantidadEsperada;

    CatalogoDatasets(String archivo, int cantidadEsperada) {
        this.archivo = archivo;
        this.cantidadEsperada = cantidadEsperada;
    }

    public String archivo() {
        return archivo;
    }

    public int cantidadEsperada() {
        return cantidadEsperada;
    }

    public static CatalogoDatasets porNombre(String nombre) {
        if (nombre == null) {
            throw new IllegalArgumentException("Dataset no especificado");
        }
        try {
            return valueOf(nombre.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Dataset no reconocido: " + nombre + ". Opciones: WG59, USCAP, SGB128", ex);
        }
    }
}
