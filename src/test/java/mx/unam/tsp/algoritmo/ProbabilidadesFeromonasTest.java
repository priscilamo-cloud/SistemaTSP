package mx.unam.tsp.algoritmo;

import mx.unam.tsp.datos.MatrizDistancias;
import mx.unam.tsp.modelo.Ciudad;
import mx.unam.tsp.modelo.Dataset;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ProbabilidadesFeromonasTest {
    @Test
    void probabilidadFavoreceDistanciaCortaYNormaliza() {
        Dataset d=new Dataset("linea", List.of(new Ciudad(0,0,0),
                new Ciudad(1,1,0),new Ciudad(2,2,0)));
        Feromonas feromonas=new Feromonas(3,2);
        double[][] logs=new double[3][3];
        SelectorProbabilistico.actualizarLogPesos(logs,feromonas,new MatrizDistancias(d),1,1);
        double[] p=SelectorProbabilistico.probabilidades(0,new boolean[]{true,false,false},logs);
        assertEquals(0,p[0]);
        assertEquals(2.0/3,p[1],1e-12);
        assertEquals(1.0/3,p[2],1e-12);
        assertEquals(1,p[0]+p[1]+p[2],1e-12);
    }

    @Test
    void feromonaSimetricaConEvaporacionYRefuerzo() {
        Feromonas f=new Feromonas(3,2);
        double[][] d=new double[3][3];
        Feromonas.depositar(d,new int[]{0,1,2,0},4,100);
        assertEquals(25,d[0][1],1e-12);
        f.actualizar(0.5,d);
        assertEquals(26,f.obtener(0,1),1e-12);
        assertEquals(f.obtener(0,1),f.obtener(1,0),1e-12);
    }

    @Test
    void ceroDistanciaNoProduceProbabilidadesNoFinitas() {
        Dataset ds=new Dataset("iguales",List.of(new Ciudad(0,1,1),
                new Ciudad(1,1,1),new Ciudad(2,2,2)));
        double[][] pesos=new double[3][3];
        SelectorProbabilistico.actualizarLogPesos(pesos,new Feromonas(3,1),
                new MatrizDistancias(ds),1,5);
        double[] p=SelectorProbabilistico.probabilidades(0,
                new boolean[]{true,false,false},pesos);
        assertTrue(Double.isFinite(p[1]));
        assertTrue(Double.isFinite(p[2]));
        assertEquals(1,p[1]+p[2],1e-12);
    }
}
