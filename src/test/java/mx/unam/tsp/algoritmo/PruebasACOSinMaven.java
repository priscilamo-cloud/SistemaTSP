package mx.unam.tsp.algoritmo;

import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.datos.MatrizDistancias;
import mx.unam.tsp.exportacion.ExportadorConvergencia;
import mx.unam.tsp.modelo.Ciudad;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.RegistroIteracion;
import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.modelo.SeleccionInicio;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/** Pruebas de motor independientes de Maven/JUnit (solo JDK 21). */
public final class PruebasACOSinMaven {
    private static int comprobaciones;
    private PruebasACOSinMaven() { }

    private static void afirmar(boolean condicion, String descripcion) {
        comprobaciones++;
        if (!condicion) throw new AssertionError("Fallo: " + descripcion);
    }

    private static void cerca(double actual, double esperado, double epsilon, String descripcion) {
        afirmar(Math.abs(actual - esperado) <= epsilon, descripcion + ": " + actual + " != " + esperado);
    }

    private static void falla(Runnable trabajo, String descripcion) {
        boolean fallo = false;
        try { trabajo.run(); } catch (IllegalArgumentException esperado) { fallo = true; }
        afirmar(fallo, descripcion);
    }

    private static Dataset puntos(double[][] xy) {
        java.util.ArrayList<Ciudad> ciudades = new java.util.ArrayList<>();
        for (int i = 0; i < xy.length; i++) ciudades.add(new Ciudad(i, xy[i][0], xy[i][1]));
        return new Dataset("prueba", ciudades);
    }

    private static ConfiguracionACO config(int hormigas, int iteraciones, long semilla, SeleccionInicio inicio) {
        return new ConfiguracionACO(hormigas, iteraciones, 1, 3, 0.2, 100, semilla, inicio);
    }

    public static void main(String[] args) throws Exception {
        Path directorio = args.length > 0 ? Path.of(args[0]) : Path.of("datos");
        Dataset triangulo = puntos(new double[][] {{0,0},{1,0},{0,1}});
        MatrizDistancias d3 = new MatrizDistancias(triangulo);
        double coste = ValidadorRuta.validarYCalcular(new int[]{0,1,2,0},0,d3);
        cerca(coste, 2 + Math.sqrt(2), 1e-12, "cierre y coste de triángulo");
        falla(() -> ValidadorRuta.validarYCalcular(new int[]{0,1,1,0},0,d3), "ruta con repetición");
        falla(() -> ValidadorRuta.validarYCalcular(new int[]{0,1,2},0,d3), "ruta sin cierre");
        falla(() -> ValidadorRuta.validarYCalcular(new int[]{1,0,2,1},0,d3), "origen incorrecto");
        falla(() -> SeleccionInicio.manual(0), "inicio manual 0 rechazado");
        falla(() -> SeleccionInicio.manual(4).resolver(3, new Random(1)), "inicio manual fuera del dataset");
        falla(() -> new ConfiguracionACO(10, 20, Double.POSITIVE_INFINITY, 2, 0.2, 100, 1,
                SeleccionInicio.manual(1)), "alfa infinita");
        falla(() -> new ConfiguracionACO(10, 20, 1, 2, 0, 100, 1,
                SeleccionInicio.manual(1)), "rho cero");

        Dataset eleccion = puntos(new double[][] {{0,0},{1,0},{2,0}});
        MatrizDistancias dE = new MatrizDistancias(eleccion);
        Feromonas f = new Feromonas(3, 2.0);
        double[][] logPesos = new double[3][3];
        SelectorProbabilistico.actualizarLogPesos(logPesos, f, dE, 1, 1);
        double[] prob = SelectorProbabilistico.probabilidades(0,
                new boolean[]{true,false,false}, logPesos);
        cerca(prob[0], 0, 1e-12, "ciudad visitada no seleccionable");
        cerca(prob[1], 2.0 / 3, 1e-12, "probabilidad transicion corta");
        cerca(prob[2], 1.0 / 3, 1e-12, "probabilidad transicion larga");
        cerca(prob[0]+prob[1]+prob[2], 1, 1e-12, "distribución suma 1");
        double[][] deposito = new double[3][3];
        Feromonas.depositar(deposito, new int[]{0,1,2,0}, 4, 100);
        cerca(deposito[0][1],25,1e-12,"deposito Q/L");
        cerca(deposito[1][0],25,1e-12,"refuerzo simetrico");
        f.actualizar(0.5, deposito);
        cerca(f.obtener(0,1),26,1e-12,"evaporacion y refuerzo");
        cerca(f.obtener(1,0),26,1e-12,"feromonas simetricas");
        afirmar(Double.isFinite(Feromonas.acotarInicial(Double.POSITIVE_INFINITY)), "feromona inicial acotada");

        Dataset cuadrado = puntos(new double[][] {{0,0},{1,0},{1,1},{0,1}});
        ResultadoACO rCuadrado = MotorACO.ejecutar(cuadrado, config(30,30,42,SeleccionInicio.manual(1)));
        cerca(rCuadrado.mejorRuta().distanciaTotal(),4,1e-10,"optimo conocido del cuadrado");
        afirmar(rCuadrado.mejorRuta().cantidadCiudades()==4,"cuadrado completo");
        afirmar(rCuadrado.historial().size()==30,"iteraciones cuadrado");
        comprobarHistorial(rCuadrado);

        Dataset uno = puntos(new double[][] {{2,3}});
        ResultadoACO rUno = MotorACO.ejecutar(uno, config(5,5,1,SeleccionInicio.manual(1)));
        afirmar(java.util.Arrays.equals(rUno.mejorRuta().indices(),new int[]{0,0}),"N=1");
        cerca(rUno.mejorRuta().distanciaTotal(),0,0,"N=1 coste cero");
        Dataset dos = puntos(new double[][] {{0,0},{3,4}});
        ResultadoACO rDos = MotorACO.ejecutar(dos, config(5,5,1,SeleccionInicio.manual(2)));
        cerca(rDos.mejorRuta().distanciaTotal(),10,1e-12,"N=2 ida y vuelta");
        Dataset iguales = puntos(new double[][] {{1,2},{1,2},{1,2}});
        ResultadoACO rIguales = MotorACO.ejecutar(iguales, config(5,5,1,SeleccionInicio.manual(1)));
        cerca(rIguales.mejorRuta().distanciaTotal(),0,0,"coordenadas coincidentes");

        AtomicBoolean cancelar = new AtomicBoolean(true);
        ResultadoACO inmediato = MotorACO.ejecutar(cuadrado, config(10,10,1,SeleccionInicio.manual(1)),
                cancelar::get, r -> { throw new AssertionError("No debía publicarse progreso"); });
        afirmar(inmediato.estado()==ResultadoACO.Estado.CANCELADO,"cancelacion inmediata estado");
        afirmar(!inmediato.tieneRuta() && inmediato.historial().isEmpty(),"cancelacion antes de primer tour");
        cancelar.set(false);
        ResultadoACO parcial = MotorACO.ejecutar(cuadrado, config(10,10,1,SeleccionInicio.manual(1)),
                cancelar::get, r -> { if (r.iteracion()==3) cancelar.set(true); });
        afirmar(parcial.estado()==ResultadoACO.Estado.CANCELADO,"cancelacion parcial estado");
        afirmar(parcial.historial().size()==3 && parcial.tieneRuta(),"cancelacion conserva solo iteraciones completas");
        AtomicInteger consultas = new AtomicInteger();
        ResultadoACO duranteHormiga = MotorACO.ejecutar(cuadrado, config(10,10,1,SeleccionInicio.manual(1)),
                () -> consultas.incrementAndGet() >= 3, r -> { });
        afirmar(!duranteHormiga.tieneRuta() && duranteHormiga.estado()==ResultadoACO.Estado.CANCELADO,
                "cancelacion durante primera hormiga");

        for (CatalogoDatasets tipo : CatalogoDatasets.values()) {
            Dataset ds = LectorCoordenadas.cargar(directorio,tipo);
            ConfiguracionACO cfg = config(12,30,42,SeleccionInicio.manual(1));
            ResultadoACO r = MotorACO.ejecutar(ds,cfg);
            ResultadoACO mismo = MotorACO.ejecutar(ds,cfg);
            afirmar(r.estado()==ResultadoACO.Estado.COMPLETADO,"ejecucion completa " + tipo);
            afirmar(r.historial().size()==cfg.iteraciones(),"cantidad iteraciones " + tipo);
            afirmar(java.util.Arrays.equals(r.mejorRuta().indices(), mismo.mejorRuta().indices()),
                    "reproducibilidad ruta " + tipo);
            cerca(r.mejorRuta().distanciaTotal(),mismo.mejorRuta().distanciaTotal(),0,
                    "reproducibilidad distancia " + tipo);
            MatrizDistancias matriz = new MatrizDistancias(ds);
            cerca(ValidadorRuta.validarYCalcular(r.mejorRuta().indices(),0,matriz),
                    r.mejorRuta().distanciaTotal(),1e-8,"recalculo de costo " + tipo);
            comprobarHistorial(r);
            ResultadoACO aleatorio = MotorACO.ejecutar(ds,
                    config(3,3,12,SeleccionInicio.aleatorio()));
            afirmar(aleatorio.ciudadInicialVisible()>=1 && aleatorio.ciudadInicialVisible()<=ds.cantidad(),
                    "origen aleatorio válido " + tipo);
        }
        Path archivo = Files.createTempFile("tsp_prueba_", ".csv");
        Files.delete(archivo);
        try {
            ExportadorConvergencia.guardar(archivo,rCuadrado);
            List<String> lineas = Files.readAllLines(archivo, StandardCharsets.UTF_8);
            afirmar(lineas.size()==31,"30 iteraciones + cabecera CSV");
            afirmar(lineas.get(0).equals("iteracion,mejor_iteracion,mejor_hasta_ahora,tiempo_acumulado_ms"),
                    "cabecera CSV");
            String[] ultima = lineas.get(lineas.size()-1).split(",");
            cerca(Double.parseDouble(ultima[2]),rCuadrado.mejorRuta().distanciaTotal(),1e-10,
                    "último histórico CSV coincide con mejor ruta");
            boolean impidioSobrescritura=false;
            try {ExportadorConvergencia.guardar(archivo,rCuadrado);}
            catch (java.nio.file.FileAlreadyExistsException esperado) {impidioSobrescritura=true;}
            afirmar(impidioSobrescritura,"no sobreescribir CSV existente");
        } finally { Files.deleteIfExists(archivo); }
        System.out.println("ACO: PRUEBAS CORRECTAS: " + comprobaciones + " verificaciones");
    }

    private static void comprobarHistorial(ResultadoACO resultado) {
        double anterior=Double.POSITIVE_INFINITY;
        int i=0;
        for (RegistroIteracion r : resultado.historial()) {
            afirmar(r.iteracion()==++i,"secuencia de iteraciones");
            afirmar(r.mejorHistorico()<=anterior,"histórico no creciente");
            afirmar(r.mejorHistorico()<=r.mejorIteracion(),"histórico no excede actual");
            anterior=r.mejorHistorico();
        }
        cerca(anterior,resultado.mejorRuta().distanciaTotal(),0,"final histórico coincide con ruta");
    }
}
