package mx.unam.tsp;

import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.datos.DatosInvalidosException;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.datos.MatrizDistancias;
import mx.unam.tsp.modelo.Ciudad;
import mx.unam.tsp.modelo.Dataset;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Pruebas independientes de JUnit: se pueden ejecutar solo con el JDK. */
public final class PruebasSinMaven {
    private static int verificaciones;

    public static void main(String[] args) throws Exception {
        Path directorio = args.length > 0 ? Path.of(args[0]) : Path.of("datos");
        for (CatalogoDatasets tipo : CatalogoDatasets.values()) {
            Dataset dataset = LectorCoordenadas.cargar(directorio, tipo);
            comprobar(dataset.cantidad() == tipo.cantidadEsperada(), "cantidad " + tipo);
            comprobar(dataset.ciudadPorNumero(1).indice() == 0, "convención de índices " + tipo);
            MatrizDistancias matriz = new MatrizDistancias(dataset);
            comprobar(matriz.cantidad() == tipo.cantidadEsperada(), "dimensión " + tipo);
            for (int i = 0; i < matriz.cantidad(); i++) {
                comprobar(matriz.distancia(i,i) == 0, "diagonal cero " + tipo);
                for (int j = 0; j < matriz.cantidad(); j++) {
                    comprobar(Double.isFinite(matriz.distancia(i, j)), "distancia finita " + tipo);
                    comprobar(matriz.distancia(i,j) == matriz.distancia(j,i), "simetría " + tipo);
                    comprobar(matriz.distancia(i,j) >= 0, "no negatividad " + tipo);
                }
            }
        }

        Dataset cuadrado = new Dataset("cuadrado", List.of(
                new Ciudad(0, 0, 0), new Ciudad(1, 3, 4),
                new Ciudad(2, 3, 0), new Ciudad(3, 0, 4)));
        comprobar(new MatrizDistancias(cuadrado).distancia(0,1) == 5, "distancia 3-4-5");
        comprobar(new MatrizDistancias(cuadrado).distancia(0,0) == 0, "distancia propia");
        comprobar(new Dataset("coincidentes", List.of(new Ciudad(0,0,0),new Ciudad(1,0,0)))
                .ciudades().size() == 2, "coordenadas coincidentes permitidas");
        comprobar(new MatrizDistancias(new Dataset("coincidentes", List.of(
                new Ciudad(0,0,0),new Ciudad(1,0,0)))).distancia(0,1) == 0,
                "distancia entre dos ciudades coincidentes");
        comprobarFallo(() -> cuadrado.ciudadPorNumero(0), IllegalArgumentException.class,
                "ciudad visible cero rechazado");
        comprobarFallo(() -> new Ciudad(0,Double.NaN,0), IllegalArgumentException.class,
                "NaN rechazado");
        comprobarFallo(() -> new Dataset("roto", List.of(new Ciudad(1,0,0))),
                IllegalArgumentException.class,"índices inconsistentes");
        comprobarFallo(() -> new Dataset("vacio", List.of()),
                IllegalArgumentException.class,"dataset vacío");

        comprobarFallo(() -> LectorCoordenadas.leer(Path.of("archivo_que_no_existe_123456.txt"), "FALLA", 1),
                DatosInvalidosException.class, "archivo inexistente");

        Path temp = Files.createTempFile("tsp_lectura_", ".txt");
        try {
            Files.writeString(temp, "# comentario\n\n -2.5  3.0\n 4 -1\n");
            Dataset leido = LectorCoordenadas.leer(temp,"DOS",2);
            comprobar(leido.ciudades().get(0).x() == -2.5, "comentarios y negativos");
            comprobar(leido.ciudades().get(1).y() == -1, "segundo registro");
            comprobarFallo(() -> LectorCoordenadas.leer(temp,"DOS",3),
                    DatosInvalidosException.class,"registro faltante");
            comprobarFallo(() -> LectorCoordenadas.leer(temp,"DOS",1),
                    DatosInvalidosException.class,"registro extra");
            for (String caso : List.of("1 2 3\n", "a 4\n", "NaN 2\n", "Infinity 3\n", "1,5 2\n")) {
                Files.writeString(temp, caso);
                comprobarFallo(() -> LectorCoordenadas.leer(temp,"FALLA",1),
                        DatosInvalidosException.class,"registro inválido " + caso.trim());
            }
        } finally {
            Files.deleteIfExists(temp);
        }
        System.out.println("PRUEBAS CORRECTAS: " + verificaciones + " verificaciones");
    }

    private static void comprobar(boolean condicion, String detalle) {
        verificaciones++;
        if (!condicion) throw new AssertionError("FALLÓ: " + detalle);
    }

    private static void comprobarFallo(Operacion operacion, Class<? extends Exception> esperado, String detalle)
            throws Exception {
        verificaciones++;
        try {
            operacion.ejecutar();
        } catch (Exception ex) {
            if (esperado.isInstance(ex)) return;
            throw new AssertionError("Excepción diferente en " + detalle, ex);
        }
        throw new AssertionError("No se rechazó: " + detalle);
    }

    @FunctionalInterface
    private interface Operacion { void ejecutar() throws Exception; }
}
