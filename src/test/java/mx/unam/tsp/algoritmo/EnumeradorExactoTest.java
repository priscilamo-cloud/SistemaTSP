package mx.unam.tsp.algoritmo;

import mx.unam.tsp.datos.MatrizDistancias;
import mx.unam.tsp.modelo.Ciudad;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.modelo.SeleccionInicio;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class EnumeradorExactoTest {
    @Test void comparaACOConOraculoDeCuatroADiezCiudades() {
        Random random = new Random(9123);
        for (int n = 4; n <= 10; n++) {
            List<Ciudad> ciudades = new ArrayList<>();
            for (int i=0; i<n; i++) ciudades.add(new Ciudad(i,random.nextInt(50),random.nextInt(50)));
            Dataset dataset = new Dataset("PRUEBA", ciudades);
            MatrizDistancias d = new MatrizDistancias(dataset);
            double optimo = EnumeradorExacto.distanciaOptima(d, 0);
            double vecino = VecinoMasCercano.construir(d, 0).distanciaTotal();
            ResultadoACO aco = MotorACO.ejecutar(dataset,
                    new ConfiguracionACO(18, 30, 1, 2, 0.1, 100, 42, SeleccionInicio.manual(1)));
            assertTrue(optimo <= vecino + 1e-9, "El vecino no puede mejorar al óptimo exacto");
            assertTrue(optimo <= aco.mejorRuta().distanciaTotal() + 1e-9,
                    "ACO no puede superar al óptimo exacto");
            assertEquals(30, aco.historial().size());
        }
    }
    @Test void optimoCuadrado() {
        Dataset cuadrado = new Dataset("CUADRADO", List.of(
                new Ciudad(0,0,0), new Ciudad(1,1,0),
                new Ciudad(2,1,1), new Ciudad(3,0,1)));
        assertEquals(4.0, EnumeradorExacto.distanciaOptima(new MatrizDistancias(cuadrado),0), 1e-12);
    }
}
