package mx.unam.tsp.cli;

import mx.unam.tsp.algoritmo.MotorACO;
import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.exportacion.ExportadorConvergencia;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.modelo.SeleccionInicio;

import java.nio.file.Path;
import java.util.Locale;

/** Prueba manual de Fase 2; sin interfaz gráfica. */
public final class EjecutarACO {
    private EjecutarACO() { }

    public static void main(String[] args) {
        try {
            iniciar(args);
        } catch (Exception ex) {
            System.err.println("Error: " + ex.getMessage());
            System.err.println("Uso: EjecutarACO WG59|USCAP|SGB128 [--inicio N|aleatorio] "
                    + "[--hormigas N|igual] [--iteraciones N] [--alfa X] [--beta X] "
                    + "[--rho X] [--q X] [--semilla N] [--datos DIRECTORIO] [--csv ARCHIVO]");
            System.exit(1);
        }
    }

    private static void iniciar(String[] args) throws Exception {
        CatalogoDatasets datasetElegido = CatalogoDatasets.porNombre(args.length > 0 ? args[0] : "WG59");
        int hormigas = 50;
        int iteraciones = 500;
        double alfa = 1.0;
        double beta = 5.0;
        double rho = 0.5;
        double q = 100;
        long semilla = 42;
        SeleccionInicio inicio = SeleccionInicio.manual(1);
        Path directorio = Path.of("datos");
        Path csv = null;
        if (args.length > 0 && (args.length - 1) % 2 != 0) {
            throw new IllegalArgumentException("Cada opción debe llevar un valor");
        }
        for (int i = 1; i < args.length; i += 2) {
            String opcion = args[i];
            String valor = args[i + 1];
            switch (opcion) {
                case "--inicio" -> inicio = valor.equalsIgnoreCase("aleatorio")
                        ? SeleccionInicio.aleatorio() : SeleccionInicio.manual(Integer.parseInt(valor));
                case "--hormigas" -> hormigas = valor.equalsIgnoreCase("igual")
                        ? datasetElegido.cantidadEsperada() : Integer.parseInt(valor);
                case "--iteraciones" -> iteraciones = Integer.parseInt(valor);
                case "--alfa" -> alfa = Double.parseDouble(valor);
                case "--beta" -> beta = Double.parseDouble(valor);
                case "--rho" -> rho = Double.parseDouble(valor);
                case "--q" -> q = Double.parseDouble(valor);
                case "--semilla" -> semilla = Long.parseLong(valor);
                case "--datos" -> directorio = Path.of(valor);
                case "--csv" -> csv = Path.of(valor);
                default -> throw new IllegalArgumentException("Opción no reconocida: " + opcion);
            }
        }
        Dataset dataset = LectorCoordenadas.cargar(directorio, datasetElegido);
        ConfiguracionACO config = new ConfiguracionACO(hormigas, iteraciones, alfa, beta, rho, q,
                semilla, inicio);
        System.out.printf(Locale.ROOT, "ACO / Ant System: %s (%d ciudades)%n",
                dataset.nombre(), dataset.cantidad());
        ResultadoACO resultado = MotorACO.ejecutar(dataset, config);
        System.out.printf(Locale.ROOT, "Estado: %s; iteraciones: %d; inicio: %d; semilla: %d%n",
                resultado.estado(), resultado.iteracionesRealizadas(), resultado.ciudadInicialVisible(), semilla);
        System.out.printf(Locale.ROOT, "Vecino más cercano: %.6f; mejor ACO: %.6f; tiempo: %d ms%n",
                resultado.referenciaVecinoMasCercano(), resultado.mejorRuta().distanciaTotal(),
                resultado.tiempoTotalMs());
        System.out.println("Ruta (índices visibles): " + resultado.mejorRuta().secuenciaVisible());
        if (csv != null) {
            ExportadorConvergencia.guardar(csv, resultado);
            System.out.println("Convergencia CSV: " + csv.toAbsolutePath());
        }
    }
}
