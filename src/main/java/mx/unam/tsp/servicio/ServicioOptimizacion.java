package mx.unam.tsp.servicio;

import javafx.application.Platform;
import javafx.concurrent.Task;
import mx.unam.tsp.algoritmo.MotorACO;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.RegistroIteracion;
import mx.unam.tsp.modelo.ResultadoACO;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Mantiene el motor fuera del hilo JavaFX y devuelve resultados parciales cancelados con seguridad. */
public final class ServicioOptimizacion {
    private final AtomicBoolean cancelar = new AtomicBoolean();
    private boolean activo;

    public Task<ResultadoACO> preparar(Dataset dataset, ConfiguracionACO config,
                                        Consumer<RegistroIteracion> progreso) {
        Objects.requireNonNull(dataset);
        Objects.requireNonNull(config);
        Objects.requireNonNull(progreso);
        if (activo) throw new IllegalStateException("Ya hay una ejecución en curso");
        activo = true;
        cancelar.set(false);
        return new Task<>() {
            @Override protected ResultadoACO call() {
                return MotorACO.ejecutar(dataset,config,cancelar::get, registro -> {
                    // Se limita el número de actualizaciones para no saturar la cola gráfica.
                    if (registro.iteracion()==1 || registro.iteracion()==config.iteraciones()
                            || registro.iteracion()%Math.max(1, config.iteraciones()/150)==0) {
                        Platform.runLater(() -> progreso.accept(registro));
                    }
                });
            }
        };
    }

    /** No llamar Task.cancel(): queremos recuperar el estado CANCELADO y cualquier ruta válida. */
    public void solicitarCancelacion() { cancelar.set(true); }
    public void finalizar() { activo = false; }
    public boolean estaActivo() { return activo; }
}
