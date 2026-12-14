package mx.unam.tsp.cli;

import mx.unam.tsp.algoritmo.MotorACO;
import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.experimentos.AnalisisConvergencia;
import mx.unam.tsp.experimentos.Estadisticas;
import mx.unam.tsp.exportacion.ExportadorConvergencia;
import mx.unam.tsp.exportacion.ExportadorReporte;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.modelo.SeleccionInicio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Estudio reproducible de Ant System con múltiples semillas y combinaciones de parámetros.
 * Es independiente de JavaFX, nunca sobrescribe un lote existente y escribe cifras reales.
 */
public final class PorLotes {
    private PorLotes() { }
    private static final DateTimeFormatter IDENTIFICADOR =
            DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss_SSS", Locale.ROOT);

    public record Opciones(List<CatalogoDatasets> datasets, Path datos, Path salida,
                           int iteraciones, List<Integer> hormigas, List<Double> alfas,
                           List<Double> betas, List<Double> rhos, List<Double> qs,
                           List<Long> semillas, SeleccionInicio inicio, boolean curvas) {
        public Opciones {
            datasets = List.copyOf(datasets);
            hormigas = List.copyOf(hormigas);
            alfas = List.copyOf(alfas);
            betas = List.copyOf(betas);
            rhos = List.copyOf(rhos);
            qs = List.copyOf(qs);
            semillas = List.copyOf(semillas);
            Objects.requireNonNull(datos);
            Objects.requireNonNull(salida);
            Objects.requireNonNull(inicio);
            long total = (long) datasets.size() * hormigas.size() * alfas.size()
                    * betas.size() * rhos.size() * qs.size() * semillas.size();
            if (total < 1 || total > 240) {
                throw new IllegalArgumentException("El lote debe tener entre 1 y 240 ejecuciones (actual: " + total + ")");
            }
            if (iteraciones < 1 || iteraciones > 1_000_000) {
                throw new IllegalArgumentException("Iteraciones fuera de rango");
            }
        }
        public int total() {
            return (int) ((long) datasets.size() * hormigas.size() * alfas.size()
                    * betas.size() * rhos.size() * qs.size() * semillas.size());
        }
    }

    private record Clave(String dataset, int hormigas, int iteraciones,
                         double alfa, double beta, double rho, double q) { }

    private record Fila(Clave clave, long semilla, ResultadoACO resultado,
                        AnalisisConvergencia convergencia, double mejoraPct, Path carpeta) { }

    public static void main(String[] args) {
        try {
            Path carpeta = ejecutar(parsear(args));
            System.out.println("Resultados guardados en: " + carpeta.toAbsolutePath());
        } catch (Exception ex) {
            System.err.println("Error al ejecutar experimento: " + ex.getMessage());
            System.err.println("Uso: PorLotes [--dataset WG59,USCAP,SGB128|todos] "
                    + "[--iteraciones N] [--hormigas 50,igual] "
                    + "[--alfa 1] [--beta 2,5] [--rho 0.1,0.5] [--q 100] "
                    + "[--semillas 42,43,44] [--inicio 1|aleatorio] "
                    + "[--curvas si|no] [--datos directorio] [--salida directorio]");
            System.exit(1);
        }
    }

    public static Opciones parsear(String[] args) {
        List<CatalogoDatasets> datasets = List.of(CatalogoDatasets.WG59);
        Path datos = Path.of("datos");
        Path salida = Path.of("resultados", "experimentos");
        int iteraciones = 200;
        List<Integer> hormigas = List.of(50); // -1 representa H=N
        List<Double> alfas = List.of(1.0);
        List<Double> betas = List.of(5.0);
        List<Double> rhos = List.of(0.5);
        List<Double> qs = List.of(100.0);
        List<Long> semillas = List.of(42L, 43L, 44L);
        SeleccionInicio inicio = SeleccionInicio.manual(1);
        boolean curvas = false;
        if (args.length % 2 != 0) throw new IllegalArgumentException("Las opciones requieren valor");
        for (int i = 0; i < args.length; i += 2) {
            String valor = args[i + 1];
            switch (args[i]) {
                case "--dataset" -> datasets = valor.equalsIgnoreCase("todos")
                        ? Arrays.asList(CatalogoDatasets.values())
                        : Arrays.stream(valor.split(",", -1)).map(CatalogoDatasets::porNombre).distinct().toList();
                case "--datos" -> datos = Path.of(valor);
                case "--salida" -> salida = Path.of(valor);
                case "--iteraciones" -> iteraciones = Integer.parseInt(valor);
                case "--hormigas" -> hormigas = Arrays.stream(valor.split(",", -1))
                        .map(v -> v.equalsIgnoreCase("igual") ? -1 : Integer.parseInt(v)).distinct().toList();
                case "--alfa" -> alfas = decimales(valor);
                case "--beta" -> betas = decimales(valor);
                case "--rho" -> rhos = decimales(valor);
                case "--q" -> qs = decimales(valor);
                case "--semillas" -> semillas = Arrays.stream(valor.split(",", -1))
                        .map(Long::parseLong).distinct().toList();
                case "--inicio" -> inicio = valor.equalsIgnoreCase("aleatorio")
                        ? SeleccionInicio.aleatorio() : SeleccionInicio.manual(Integer.parseInt(valor));
                case "--curvas" -> curvas = switch (valor.toLowerCase(Locale.ROOT)) {
                    case "si", "true" -> true;
                    case "no", "false" -> false;
                    default -> throw new IllegalArgumentException("--curvas acepta si o no");
                };
                default -> throw new IllegalArgumentException("Opción desconocida: " + args[i]);
            }
        }
        if (hormigas.stream().anyMatch(h -> h == 0 || h < -1))
            throw new IllegalArgumentException("Hormigas debe ser entero positivo o 'igual'");
        // Validación de rango mediante ConfiguracionACO, antes de ejecutar una sola corrida.
        for (int h : hormigas) for (double a : alfas) for (double b : betas)
            for (double r : rhos) for (double q : qs)
                new ConfiguracionACO(h == -1 ? 1 : h, iteraciones, a, b, r, q, 42L, inicio);
        return new Opciones(datasets, datos, salida, iteraciones, hormigas, alfas,
                betas, rhos, qs, semillas, inicio, curvas);
    }

    private static List<Double> decimales(String csv) {
        return Arrays.stream(csv.split(",", -1)).map(Double::parseDouble).distinct().toList();
    }

    /** Devuelve el directorio efectivamente creado; dos llamadas nunca comparten ruta. */
    public static Path ejecutar(Opciones opciones) throws IOException {
        Objects.requireNonNull(opciones, "Opciones requeridas");
        // Carga previa: evita comenzar un lote si algún dataset tiene un error.
        Map<CatalogoDatasets, Dataset> preparados = new LinkedHashMap<>();
        for (CatalogoDatasets tipo : opciones.datasets()) {
            preparados.put(tipo, LectorCoordenadas.cargar(opciones.datos(), tipo));
        }
        Path lote = crearCarpetaUnica(opciones.salida());
        List<Fila> filas = new ArrayList<>();
        Path marcadorPendiente = lote.resolve("LOTE_INCOMPLETO.txt");
        Files.writeString(marcadorPendiente, "El proceso no termino: no usar como resumen de un estudio completo.\n",
                StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        StringBuilder corridas = new StringBuilder("dataset,alfa,beta,rho,Q,hormigas,iteraciones,semilla,ciudad_inicial,"
                + "distancia_aco,distancia_vecino,mejora_porcentual,ultima_mejora,iteraciones_sin_mejora,"
                + "cantidad_mejoras,tiempo_ms,estado,carpeta\n");
        Path csvCorridas = lote.resolve("corridas.csv");
        Files.writeString(csvCorridas, corridas.toString(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW);
        int numero = 0;
        for (Dataset dataset : preparados.values()) {
            for (int h : opciones.hormigas()) for (double alfa : opciones.alfas())
                for (double beta : opciones.betas()) for (double rho : opciones.rhos())
                    for (double q : opciones.qs()) for (long semilla : opciones.semillas()) {
                        int hormigas = h < 0 ? dataset.cantidad() : h;
                        ConfiguracionACO config = new ConfiguracionACO(hormigas, opciones.iteraciones(),
                                alfa, beta, rho, q, semilla, opciones.inicio());
                        ResultadoACO resultado = MotorACO.ejecutar(dataset, config);
                        if (resultado.estado() != ResultadoACO.Estado.COMPLETADO || !resultado.tieneRuta()) {
                            throw new IllegalStateException("Corrida incompleta en " + dataset.nombre());
                        }
                        AnalisisConvergencia analisis = AnalisisConvergencia.calcular(resultado);
                        double costo = resultado.mejorRuta().distanciaTotal();
                        double referencia = resultado.referenciaVecinoMasCercano();
                        double mejora = referencia == 0 ? 0 : (referencia - costo) / referencia * 100.0;
                        Clave clave = new Clave(dataset.nombre(), hormigas, opciones.iteraciones(), alfa, beta, rho, q);
                        String subnombre = String.format(Locale.ROOT, "corrida_%03d_%s_semilla_%d",
                                ++numero, dataset.nombre(), semilla);
                        Path carpeta = lote.resolve(subnombre);
                        Files.createDirectory(carpeta);
                        ExportadorReporte.guardar(carpeta.resolve("reporte_tsp.txt"), resultado,
                                opciones.curvas());
                        if (opciones.curvas()) {
                            ExportadorConvergencia.guardar(carpeta.resolve("convergencia.csv"), resultado);
                        }
                        Fila fila = new Fila(clave, semilla, resultado, analisis, mejora, lote.relativize(carpeta));
                        filas.add(fila);
                        String registroCsv = String.format(Locale.ROOT,
                                "%s,%.6f,%.6f,%.6f,%.6f,%d,%d,%d,%d,%.12f,%.12f,%.6f,%d,%d,%d,%d,%s,%s%n",
                                clave.dataset(), alfa, beta, rho, q, hormigas, opciones.iteraciones(),
                                semilla, resultado.ciudadInicialVisible(), costo, referencia, mejora,
                                analisis.ultimaMejora(), analisis.iteracionesSinMejoraFinal(),
                                analisis.cantidadMejoras(), resultado.tiempoTotalMs(), resultado.estado(), subnombre);
                        Files.writeString(csvCorridas, registroCsv, StandardCharsets.UTF_8,
                                StandardOpenOption.APPEND);
                        System.out.printf(Locale.ROOT, "[%d/%d] %-6s beta=%g rho=%g H=%d semilla=%d "
                                        + "costo=%.6f ultima_mejora=%d%n",
                                numero, opciones.total(), dataset.nombre(), beta, rho, hormigas,
                                semilla, costo, analisis.ultimaMejora());
                    }
        }
        guardarResumen(lote.resolve("resumen.csv"), filas);
        String informacion = "Estudio de sensibilidad de ACO/Ant System\n"
                + "Cantidad total de corridas: " + opciones.total() + "\n"
                + "Convergencia individual exportada: " + opciones.curvas() + "\n"
                + "Datos: " + opciones.datos().toAbsolutePath() + "\n"
                + "Configuracion (listas = producto cartesiano):\n"
                + "Datasets=" + opciones.datasets() + "\nHormigas=" + opciones.hormigas()
                + " (-1 = N)\nAlfas=" + opciones.alfas() + "\nBetas=" + opciones.betas()
                + "\nRhos=" + opciones.rhos() + "\nQs=" + opciones.qs()
                + "\nSemillas=" + opciones.semillas() + "\nIteraciones=" + opciones.iteraciones() + "\n"
                + "Inicio=" + opciones.inicio() + "\n"
                + "Las distancias son unidades euclidianas XY; no son km ni optimos probados.\n"
                + "La desviacion de resumen.csv es MUESTRAL (denominador n-1); n=1 da 0.\n"
                + "Tiempos no reproducibles exactamente: dependen del equipo/carga.\n"
                + "Si se cambia el archivo de coordenadas, los resultados dejan de ser comparables.\n";
        Files.writeString(lote.resolve("metodologia.txt"), informacion, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        Files.delete(marcadorPendiente);
        return lote;
    }

    private static Path crearCarpetaUnica(Path base) throws IOException {
        Files.createDirectories(base);
        String fecha = LocalDateTime.now().format(IDENTIFICADOR);
        for (int intento = 0; intento < 100_000; intento++) {
            Path candidato = base.resolve("lote_" + fecha + (intento == 0 ? "" : "_" + intento));
            try {
                return Files.createDirectory(candidato);
            } catch (FileAlreadyExistsException omitida) {
                // Nunca se sobrescribe un lote; elegir sufijo único.
            }
        }
        throw new IOException("Imposible reservar un nombre único para el lote");
    }

    private static void guardarResumen(Path destino, List<Fila> filas) throws IOException {
        Map<Clave, List<Fila>> grupos = new LinkedHashMap<>();
        for (Fila fila : filas) grupos.computeIfAbsent(fila.clave(), ignorado -> new ArrayList<>()).add(fila);
        StringBuilder resumen = new StringBuilder("dataset,alfa,beta,rho,Q,hormigas,iteraciones,corridas,"
                + "minimo,maximo,media,mediana,desviacion_muestral,ultima_mejora_media,"
                + "iteraciones_sin_mejora_media,mejora_porcentual_media,semilla_mejor\n");
        for (Map.Entry<Clave, List<Fila>> grupo : grupos.entrySet()) {
            Clave k = grupo.getKey();
            List<Fila> valores = grupo.getValue();
            Estadisticas e = Estadisticas.calcular(valores.stream()
                    .mapToDouble(f -> f.resultado().mejorRuta().distanciaTotal()).toArray());
            double ultima = valores.stream().mapToInt(f -> f.convergencia().ultimaMejora()).average().orElseThrow();
            double sinMejora = valores.stream().mapToInt(f -> f.convergencia().iteracionesSinMejoraFinal()).average().orElseThrow();
            double mejora = valores.stream().mapToDouble(Fila::mejoraPct).average().orElseThrow();
            Fila mejor = valores.stream().min(java.util.Comparator.comparingDouble(
                    f -> f.resultado().mejorRuta().distanciaTotal())).orElseThrow();
            resumen.append(String.format(Locale.ROOT,
                    "%s,%.6f,%.6f,%.6f,%.6f,%d,%d,%d,%.12f,%.12f,%.12f,%.12f,%.12f,%.2f,%.2f,%.6f,%d%n",
                    k.dataset(), k.alfa(), k.beta(), k.rho(), k.q(), k.hormigas(), k.iteraciones(),
                    e.cantidad(), e.minimo(), e.maximo(), e.media(), e.mediana(), e.desviacionMuestral(),
                    ultima, sinMejora, mejora, mejor.semilla()));
        }
        Files.writeString(destino, resumen.toString(), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
    }
}
