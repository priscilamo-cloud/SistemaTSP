package mx.unam.tsp.interfaz;

import mx.unam.tsp.modelo.SeleccionInicio;
import java.util.Random;

/** Ejecutable sin JUnit para validar la regla de selección UI. */
public final class PruebaOrigenAleatorioSinMaven {
    public static void main(String[] args) {
        var s = new SeleccionadorOrigenAleatorio(new Random(42));
        int anterior = s.elegir("WG59", 59);
        for (int i = 0; i < 1000; i++) {
            int siguiente = s.elegir("WG59", 59);
            if (siguiente == anterior || siguiente < 1 || siguiente > 59) {
                throw new AssertionError("Origen repetido/fuera de rango");
            }
            anterior = siguiente;
        }
        if (SeleccionInicio.aleatorioElegido(2).resolver(5, new Random(42)) != 1) {
            throw new AssertionError("Selección del origen fijado incorrecta");
        }
        System.out.println("OK: 1000 orígenes alternos y selección registrada");
    }
}
