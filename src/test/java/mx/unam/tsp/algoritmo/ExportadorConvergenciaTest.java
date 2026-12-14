package mx.unam.tsp.algoritmo;

import mx.unam.tsp.exportacion.ExportadorConvergencia;
import mx.unam.tsp.modelo.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ExportadorConvergenciaTest {
    @TempDir Path temporal;

    @Test
    void csvCoincideConRutaYNoSobrescribe() throws Exception {
        Dataset d=new Dataset("linea",List.of(new Ciudad(0,0,0),
                new Ciudad(1,1,0),new Ciudad(2,1,1)));
        ResultadoACO r=MotorACO.ejecutar(d,new ConfiguracionACO(
                10,8,1,2,0.2,100,42,SeleccionInicio.manual(1)));
        Path archivo=temporal.resolve("subcarpeta/convergencia.csv");
        ExportadorConvergencia.guardar(archivo,r);
        List<String> lineas=Files.readAllLines(archivo);
        assertEquals(9,lineas.size());
        String[] finalCsv=lineas.get(8).split(",");
        assertEquals(r.mejorRuta().distanciaTotal(),Double.parseDouble(finalCsv[2]),1e-10);
        assertThrows(java.nio.file.FileAlreadyExistsException.class,
                ()->ExportadorConvergencia.guardar(archivo,r));
    }
}
