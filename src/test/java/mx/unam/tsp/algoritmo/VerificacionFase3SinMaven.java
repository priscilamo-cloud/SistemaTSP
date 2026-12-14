package mx.unam.tsp.algoritmo;

import mx.unam.tsp.cli.PorLotes;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.datos.MatrizDistancias;
import mx.unam.tsp.experimentos.AnalisisConvergencia;
import mx.unam.tsp.experimentos.Estadisticas;
import mx.unam.tsp.modelo.Ciudad;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.modelo.SeleccionInicio;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Pruebas intensivas de la Fase 3 sin Maven ni JUnit, aptas para Windows o Linux. */
public final class VerificacionFase3SinMaven {
    private static int aserciones;
    private VerificacionFase3SinMaven() { }
    private static void comprobar(boolean condicion, String mensaje) {
        aserciones++;
        if (!condicion) throw new AssertionError(mensaje);
    }
    private static void cerca(double obtenido, double esperado, double error, String mensaje) {
        comprobar(Math.abs(obtenido - esperado) <= error, mensaje + ": " + obtenido + " vs " + esperado);
    }
    private static Dataset crear(double[][] xy) {
        List<Ciudad> c = new ArrayList<>();
        for (int i = 0; i < xy.length; i++) c.add(new Ciudad(i, xy[i][0], xy[i][1]));
        return new Dataset("ORACULO", c);
    }
    public static void main(String[] args) throws Exception {
        Path datos = args.length > 0 ? Path.of(args[0]) : Path.of("datos");
        Estadisticas e = Estadisticas.calcular(new double[]{1, 2, 3});
        cerca(e.media(), 2, 1e-12, "media");
        cerca(e.mediana(), 2, 1e-12, "mediana");
        cerca(e.desviacionMuestral(), 1, 1e-12, "desviación muestral");
        cerca(Estadisticas.calcular(new double[]{7}).desviacionMuestral(), 0, 0, "n=1 sd=0");
        boolean error = false;
        try { Estadisticas.calcular(new double[]{Double.NaN}); }
        catch (IllegalArgumentException ex) { error = true; }
        comprobar(error, "rechaza estadísticos no finitos");

        // Para cada N en [4,10], un oráculo exacto independiente prueba que ACO no baja del óptimo.
        Random fuente = new Random(9123);
        for (int n = 4; n <= 10; n++) {
            double[][] xy = new double[n][2];
            for (int i = 0; i < n; i++) {
                xy[i][0] = fuente.nextInt(50);
                xy[i][1] = fuente.nextInt(50);
            }
            Dataset ds = crear(xy);
            MatrizDistancias distancias = new MatrizDistancias(ds);
            double optimo = EnumeradorExacto.distanciaOptima(distancias, 0);
            ResultadoACO resultado = MotorACO.ejecutar(ds,
                    new ConfiguracionACO(18, 30, 1, 2, 0.1, 100, 42, SeleccionInicio.manual(1)));
            double nn = VecinoMasCercano.construir(distancias, 0).distanciaTotal();
            comprobar(optimo <= nn + 1e-9, "óptimo <= vecino más cercano, N=" + n);
            comprobar(optimo <= resultado.mejorRuta().distanciaTotal() + 1e-9, "ACO >= óptimo, N=" + n);
            comprobar(resultado.historial().size() == 30, "historial completo N=" + n);
            AnalisisConvergencia a = AnalisisConvergencia.calcular(resultado);
            comprobar(a.ultimaMejora() >= 1 && a.ultimaMejora() <= 30, "última mejora válida");
            comprobar(a.iteracionesSinMejoraFinal() == 30-a.ultimaMejora(), "estancamiento coherente");
        }

        // Cuadrado: el óptimo de cuatro lados unitarios es cuatro.
        MatrizDistancias cuadrado = new MatrizDistancias(crear(new double[][]{{0,0},{1,0},{1,1},{0,1}}));
        cerca(EnumeradorExacto.distanciaOptima(cuadrado, 0), 4, 1e-12, "óptimo cuadrado");
        comprobar(EnumeradorExacto.distanciaOptima(cuadrado, 1) == 4, "óptimo independiente del origen");

        // Lote de integración: 2 betas * 2 semillas = 4 corridas; pruebas de no sobrescritura.
        Path temp = Files.createTempDirectory("tsp-fase3-test-");
        String[] opciones = {"--dataset","WG59","--datos",datos.toAbsolutePath().toString(),
                "--salida",temp.toString(),"--hormigas","5","--iteraciones","12",
                "--alfa","1","--beta","2,5","--rho","0.1","--q","100",
                "--semillas","42,43","--inicio","1","--curvas","si"};
        PorLotes.Opciones p = PorLotes.parsear(opciones);
        comprobar(p.total() == 4, "producto cartesiano configurado");
        Path lote1 = PorLotes.ejecutar(p);
        Path lote2 = PorLotes.ejecutar(p);
        comprobar(!lote1.equals(lote2), "no sobrescribe un lote anterior");
        for (Path lote : List.of(lote1,lote2)) {
            List<String> filas = Files.readAllLines(lote.resolve("corridas.csv"), StandardCharsets.UTF_8);
            comprobar(filas.size() == 5, "4 corridas + encabezado");
            comprobar(Files.readAllLines(lote.resolve("resumen.csv")).size() == 3,
                    "resumen de dos combinaciones");
            for (int i=1; i<filas.size();i++) {
                String[] columnas = filas.get(i).split(",",-1);
                double distancia = Double.parseDouble(columnas[9]);
                Path carpeta = lote.resolve(columnas[17]);
                List<String> csv = Files.readAllLines(carpeta.resolve("convergencia.csv"));
                comprobar(csv.size() == 13, "12 iteraciones + encabezado");
                String[] ultima = csv.getLast().split(",");
                cerca(Double.parseDouble(ultima[2]), distancia, 1e-9, "CSV vs corridas.csv");
                String txt = Files.readString(carpeta.resolve("reporte_tsp.txt"));
                String marcador = String.format(Locale.ROOT, "Distancia total: %.12f", distancia);
                comprobar(txt.contains(marcador), "TXT vs corridas.csv");
            }
        }
        System.out.println("Fase 3: " + aserciones + " aserciones correctas; "
                + "oráculo exacto 4..10, experimentos y consistencia TXT/CSV verificados.");
    }
}
