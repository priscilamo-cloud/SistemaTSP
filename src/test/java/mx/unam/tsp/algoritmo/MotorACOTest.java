package mx.unam.tsp.algoritmo;

import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.datos.MatrizDistancias;
import mx.unam.tsp.modelo.*;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.jupiter.api.Assertions.*;

class MotorACOTest {
    private static ConfiguracionACO config(int hormigas, int iteraciones, long semilla,
                                           SeleccionInicio inicio) {
        return new ConfiguracionACO(hormigas, iteraciones, 1, 3, 0.2, 100, semilla, inicio);
    }

    private static Dataset ejemplo() {
        return new Dataset("cuadrado", List.of(
                new Ciudad(0,0,0), new Ciudad(1,1,0),
                new Ciudad(2,1,1), new Ciudad(3,0,1)));
    }

    @Test
    void cuadradoTieneRutaCompletaYMejorHistoricoNoCrece() {
        ResultadoACO r = MotorACO.ejecutar(ejemplo(),config(30,40,42,SeleccionInicio.manual(1)));
        assertEquals(ResultadoACO.Estado.COMPLETADO,r.estado());
        assertEquals(40,r.historial().size());
        assertEquals(4,r.mejorRuta().distanciaTotal(),1e-10);
        assertEquals(4, r.mejorRuta().cantidadCiudades());
        assertEquals(4,new java.util.HashSet<>(java.util.Arrays.stream(
                r.mejorRuta().indices(),0,4).boxed().toList()).size());
        double anterior=Double.POSITIVE_INFINITY;
        for (RegistroIteracion i:r.historial()) {
            assertTrue(i.mejorHistorico()<=anterior);
            anterior=i.mejorHistorico();
        }
        assertEquals(r.mejorRuta().distanciaTotal(),anterior,1e-12);
    }

    @Test
    void mismaSemillaMismoRecorridoYCostos() {
        ConfiguracionACO cfg=config(12,25,2026,SeleccionInicio.aleatorio());
        ResultadoACO a=MotorACO.ejecutar(ejemplo(),cfg);
        ResultadoACO b=MotorACO.ejecutar(ejemplo(),cfg);
        assertArrayEquals(a.mejorRuta().indices(),b.mejorRuta().indices());
        assertEquals(a.ciudadInicialVisible(),b.ciudadInicialVisible());
        assertEquals(a.mejorRuta().distanciaTotal(),b.mejorRuta().distanciaTotal());
        for(int i=0;i<a.historial().size();i++) {
            assertEquals(a.historial().get(i).mejorHistorico(), b.historial().get(i).mejorHistorico());
        }
    }

    @Test
    void cancelacionAntesDeLaPrimeraIteracionNoRompeMotor() {
        ResultadoACO r=MotorACO.ejecutar(ejemplo(),config(10,10,1,SeleccionInicio.manual(1)),
                ()->true,registro->fail("No debe publicarse progreso"));
        assertEquals(ResultadoACO.Estado.CANCELADO,r.estado());
        assertFalse(r.tieneRuta());
        assertTrue(r.historial().isEmpty());
    }

    @Test
    void cancelarTrasIteracionConservaSoloResultadoCompleto() {
        AtomicBoolean cancelar=new AtomicBoolean(false);
        ResultadoACO r=MotorACO.ejecutar(ejemplo(),config(10,10,1,SeleccionInicio.manual(1)),
                cancelar::get,registro->{if(registro.iteracion()==2)cancelar.set(true);});
        assertEquals(ResultadoACO.Estado.CANCELADO,r.estado());
        assertEquals(2,r.historial().size());
        assertTrue(r.tieneRuta());
    }

    @Test
    void trataN1N2YCoordenadasCoincidentes() {
        Dataset uno=new Dataset("uno",List.of(new Ciudad(0,0,0)));
        Dataset dos=new Dataset("dos",List.of(new Ciudad(0,0,0),new Ciudad(1,3,4)));
        Dataset iguales=new Dataset("iguales",List.of(
                new Ciudad(0,0,0),new Ciudad(1,0,0),new Ciudad(2,0,0)));
        assertEquals(0,MotorACO.ejecutar(uno,config(5,5,1,SeleccionInicio.manual(1)))
                .mejorRuta().distanciaTotal());
        assertEquals(10,MotorACO.ejecutar(dos,config(5,5,1,SeleccionInicio.manual(2)))
                .mejorRuta().distanciaTotal());
        assertEquals(0,MotorACO.ejecutar(iguales,config(5,5,1,SeleccionInicio.manual(1)))
                .mejorRuta().distanciaTotal());
    }

    @Test
    void evitaOrigenInvalidoYParametrosNoFinitos() {
        assertThrows(IllegalArgumentException.class,()->SeleccionInicio.manual(0));
        assertThrows(IllegalArgumentException.class,()->MotorACO.ejecutar(ejemplo(),
                config(5,5,1,SeleccionInicio.manual(5))));
        assertThrows(IllegalArgumentException.class,()->new ConfiguracionACO(
                10,10,Double.NaN,1,0.5,100,42,SeleccionInicio.manual(1)));
    }

    @Test
    void datasetsRealesTienenCiclosValidos() throws IOException {
        for(CatalogoDatasets tipo: CatalogoDatasets.values()) {
            Dataset dataset=LectorCoordenadas.cargar(Path.of("datos"),tipo);
            ResultadoACO r=MotorACO.ejecutar(dataset, config(6,12,42,SeleccionInicio.manual(1)));
            assertEquals(dataset.cantidad()+1,r.mejorRuta().indices().length);
            assertEquals(r.mejorRuta().distanciaTotal(),ValidadorRuta.validarYCalcular(
                    r.mejorRuta().indices(),0,new MatrizDistancias(dataset)),1e-8);
        }
    }
}
