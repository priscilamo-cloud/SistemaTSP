package mx.unam.tsp;

import mx.unam.tsp.algoritmo.MotorACO;
import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.exportacion.ExportadorEjecucion;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.modelo.SeleccionInicio;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

/** Pruebas reales del motor/exportación que no necesitan JavaFX ni JUnit. */
public final class VerificacionFlujosSinMaven {
    private VerificacionFlujosSinMaven() { }

    public static void main(String[] args) throws Exception {
        Dataset d = LectorCoordenadas.cargar(Path.of("datos"),CatalogoDatasets.WG59);
        ConfiguracionACO aleatoria = new ConfiguracionACO(7,12,1,3,0.2,100,42,
                SeleccionInicio.aleatorio());
        ResultadoACO a = MotorACO.ejecutar(d,aleatoria);
        ResultadoACO b = MotorACO.ejecutar(d,aleatoria);
        check(a.ciudadInicialVisible() >= 1 && a.ciudadInicialVisible() <= 59, "índice aleatorio válido");
        check(a.ciudadInicialVisible() == b.ciudadInicialVisible(), "origen reproducible");
        check(java.util.Arrays.equals(a.mejorRuta().indices(),b.mejorRuta().indices()), "ruta reproducible");
        Path raiz = Files.createTempDirectory("tsp-flujos-v043-");
        Path uno = ExportadorEjecucion.guardar(raiz,d,a);
        check(Files.readString(uno.resolve("reporte_tsp.txt")).contains(
                "Ciudad inicial (indice 1..N): " + a.ciudadInicialVisible()),"origen en reporte");
        Path dos = ExportadorEjecucion.guardar(raiz,d,a);
        check(!uno.equals(dos),"sin sobrescritura");
        for(Path carpeta : new Path[]{uno,dos}) {
            for(String archivo : new String[]{"reporte_tsp.txt","convergencia.csv","ruta.png","convergencia.png"}) {
                check(Files.isRegularFile(carpeta.resolve(archivo)) && Files.size(carpeta.resolve(archivo)) > 0,
                        archivo + " válido");
            }
        }
        ConfiguracionACO config = new ConfiguracionACO(7,12,1,3,0.2,100,42,SeleccionInicio.manual(5));
        ResultadoACO temprano = MotorACO.ejecutar(d,config,()->true,
                registro->{throw new AssertionError("Sin progreso esperado");});
        check(temprano.estado() == ResultadoACO.Estado.CANCELADO && !temprano.tieneRuta(),
                "cancelación antes de iteración");
        try {
            ExportadorEjecucion.guardar(raiz,d,temprano);
            throw new AssertionError("No debía exportar ruta inexistente");
        } catch (IllegalArgumentException esperado) { }
        AtomicBoolean cancelar = new AtomicBoolean();
        ResultadoACO parcial = MotorACO.ejecutar(d,config,cancelar::get,
                r->{if (r.iteracion() == 2) cancelar.set(true);});
        check(parcial.estado() == ResultadoACO.Estado.CANCELADO
                && parcial.tieneRuta() && parcial.historial().size() == 2,"parcial consistente");
        Path carpetaParcial = ExportadorEjecucion.guardar(raiz,d,parcial);
        check(Files.readAllLines(carpetaParcial.resolve("convergencia.csv")).size() == 3,
                "CSV parcial: dos iteraciones + encabezado");
        check(Files.readString(carpetaParcial.resolve("reporte_tsp.txt")).contains("Estado: CANCELADO"),
                "reporte parcial etiquetado");
        System.out.println("FLUJOS CORRECTOS: origen aleatorio, cancelación temprana y parcial, "
                + "exportaciones repetidas. Carpeta temporal: " + raiz);
    }
    private static void check(boolean condicion,String mensaje) {
        if(!condicion) throw new AssertionError("FALLÓ: " + mensaje);
    }
}
