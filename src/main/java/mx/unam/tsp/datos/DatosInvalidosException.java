package mx.unam.tsp.datos;

import java.io.IOException;

/** Error de lectura o validación con información útil para el usuario. */
public class DatosInvalidosException extends IOException {
    public DatosInvalidosException(String mensaje) {
        super(mensaje);
    }
    public DatosInvalidosException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
