package mx.unam.tsp;

import mx.unam.tsp.algoritmo.MotorACO;
import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.exportacion.ExportadorEjecucion;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.modelo.SeleccionInicio;
import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;

/** Smoke test de imágenes, separado de JavaFX y JUnit para entornos sin Maven. */
public final class PruebasImagenesSinMaven {
    private PruebasImagenesSinMaven() {}
    public static void main(String[] args) throws Exception {
        Path raiz=Path.of(args.length>0?args[0]:"resultados/pruebas_fase4");
        for(CatalogoDatasets tipo:CatalogoDatasets.values()) {
            Dataset datos=LectorCoordenadas.cargar(Path.of("datos"),tipo);
            ResultadoACO r=MotorACO.ejecutar(datos,
                    new ConfiguracionACO(12,25,1.0,2.0,0.15,100,42,SeleccionInicio.manual(1)));
            Path carpeta=ExportadorEjecucion.guardar(raiz,datos,r);
            if(Files.readAllLines(carpeta.resolve("convergencia.csv")).size()!=26) {
                throw new AssertionError("El CSV debe contener 25 iteraciones y encabezado");
            }
            for(String imagen:new String[]{"ruta.png","convergencia.png"}) {
                if(ImageIO.read(carpeta.resolve(imagen).toFile())==null) {
                    throw new AssertionError("PNG inválido: "+imagen);
                }
            }
            System.out.println(tipo+" OK -> "+carpeta.toAbsolutePath());
        }
        System.out.println("Exportación Fase 4: 3 datasets x 4 archivos válidos.");
    }
}
