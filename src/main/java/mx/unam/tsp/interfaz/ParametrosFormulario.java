package mx.unam.tsp.interfaz;

import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.SeleccionInicio;

/**
 * Traduce los campos de la GUI a un modelo validado, sin depender de controles JavaFX.
 * Facilita las pruebas de entradas incorrectas sin abrir una ventana.
 */
public final class ParametrosFormulario {
    private ParametrosFormulario() {}

    public static ConfiguracionACO interpretar(
            int numeroCiudades, boolean origenAleatorio, int ciudadVisible,
            boolean hormigasIgualN, String hormigas, String iteraciones,
            String alfa, String beta, String rho, String q, String semilla) {
        if (numeroCiudades < 1) throw new IllegalArgumentException("Dataset sin ciudades");
        if (!origenAleatorio && (ciudadVisible < 1 || ciudadVisible > numeroCiudades)) {
            throw new IllegalArgumentException("La ciudad inicial debe estar entre 1 y " + numeroCiudades);
        }
        int h = hormigasIgualN ? numeroCiudades : parsearEntero("Hormigas", hormigas);
        int iter = parsearEntero("Iteraciones", iteraciones);
        double a = parsearDecimal("Alfa", alfa);
        double b = parsearDecimal("Beta", beta);
        double evaporacion = parsearDecimal("Rho", rho);
        double deposito = parsearDecimal("Q", q);
        long s = parsearSemilla(semilla);
        SeleccionInicio inicio = origenAleatorio ? SeleccionInicio.aleatorio() : SeleccionInicio.manual(ciudadVisible);
        return new ConfiguracionACO(h, iter, a, b, evaporacion, deposito, s, inicio);
    }

    private static int parsearEntero(String nombre, String valor) {
        try {return Integer.parseInt(valor.trim());}
        catch (RuntimeException ex) {throw new IllegalArgumentException(nombre + " debe ser un número entero", ex);}
    }

    private static long parsearSemilla(String valor) {
        try {return Long.parseLong(valor.trim());}
        catch (RuntimeException ex) {throw new IllegalArgumentException("Semilla debe ser un entero válido", ex);}
    }

    private static double parsearDecimal(String nombre, String valor) {
        try {return Double.parseDouble(valor.trim());}
        catch (RuntimeException ex) {throw new IllegalArgumentException(nombre + " debe ser un número decimal con punto", ex);}
    }
}
