package mx.unam.tsp.interfaz;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import mx.unam.tsp.modelo.RegistroIteracion;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.util.StringConverter;

/**
 * Gráfica de convergencia del mejor costo histórico REAL.
 * Permite ver toda la ejecución o ampliar las primeras iteraciones sin modificar datos.
 */
public final class PanelConvergencia extends VBox {
    private static final String COMPLETA = "Vista completa";
    private static final String INICIO = "Primer 20%";
    private static final String MEJORAS = "Hasta última mejora";
    private static final int LIMITE_PUNTOS = 300;

    private final NumberAxis ejeX = new NumberAxis();
    private final NumberAxis ejeY = new NumberAxis();
    private final LineChart<Number, Number> grafico = new LineChart<>(ejeX, ejeY);
    private final XYChart.Series<Number, Number> serie = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> hitos = new XYChart.Series<>();
    private final ComboBox<String> vista = new ComboBox<>();
    private final Label detalle = new Label("Sin historial de convergencia");
    private final List<RegistroIteracion> historial = new ArrayList<>();
    private int decimalesEjeY = 0;

    public PanelConvergencia() {
        setSpacing(5);
        setPadding(new Insets(5, 0, 0, 0));
        Label titulo = new Label("CONVERGENCIA REAL");
        titulo.getStyleClass().add("section-heading");
        vista.getItems().addAll(COMPLETA, INICIO, MEJORAS);
        vista.getSelectionModel().select(COMPLETA);
        vista.setPrefWidth(142);
        vista.setMinWidth(142);
        vista.getStyleClass().add("chart-selector");
        vista.setOnAction(e -> actualizar());
        HBox cabecera = new HBox(7, titulo, vista);
        cabecera.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titulo, Priority.ALWAYS);

        ejeY.setTickLabelFormatter(new StringConverter<>() {
            @Override public String toString(Number n) {
                if (n == null) return "";
                return String.format(Locale.ROOT, "%,." + decimalesEjeY + "f", n.doubleValue());
            }
            @Override public Number fromString(String s) {
                return Double.valueOf(s.replace(",", ""));
            }
        });
        ejeX.setLabel("Iteración");
        ejeY.setLabel("Mejor costo (XY)");
        ejeX.setAutoRanging(false);
        ejeY.setAutoRanging(false);
        grafico.setAnimated(false);
        grafico.setCreateSymbols(true);
        grafico.setLegendVisible(false);
        grafico.setVerticalGridLinesVisible(true);
        grafico.setAlternativeRowFillVisible(false);
        grafico.setAlternativeColumnFillVisible(false);
        grafico.setMinHeight(180);
        grafico.setPrefHeight(285);
        serie.setName("Mejor histórico");
        hitos.setName("Nuevas mejores rutas");
        grafico.getData().addAll(serie, hitos);
        detalle.getStyleClass().add("chart-detail");
        detalle.setWrapText(true);
        VBox.setVgrow(grafico, Priority.ALWAYS);
        getChildren().addAll(cabecera, grafico, detalle);
        limpiar();
    }

    public void limpiar() {
        historial.clear();
        serie.getData().clear();
        hitos.getData().clear();
        detalle.setText("Sin historial de convergencia");
        escalaEjes(0, 10, 0, 1);
    }

    public void agregar(RegistroIteracion registro) {
        if (!historial.isEmpty() && registro.iteracion() <= historial.get(historial.size() - 1).iteracion()) {
            // Ignorar notificaciones asíncronas repetidas o fuera de orden.
            return;
        }
        historial.add(registro);
        actualizar();
    }

    public void cargar(List<RegistroIteracion> registros) {
        historial.clear();
        historial.addAll(registros);
        actualizar();
    }

    private void actualizar() {
        if (historial.isEmpty()) {
            serie.getData().clear();
            hitos.getData().clear();
            detalle.setText("Sin historial de convergencia");
            escalaEjes(0, 10, 0, 1);
            return;
        }
        int ultimo = historial.get(historial.size() - 1).iteracion();
        int visibles = 0;
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        int mejoras = 0;
        int ultimaMejora = historial.get(0).iteracion();
        double anterior = Double.POSITIVE_INFINITY;

        List<RegistroIteracion> avances = new ArrayList<>();
        for (RegistroIteracion r : historial) {
            if (!Double.isFinite(anterior) || r.mejorHistorico() < anterior - Math.max(1e-9, Math.abs(anterior) * 1e-12)) {
                mejoras++;
                ultimaMejora = r.iteracion();
                avances.add(r);
            }
            anterior = r.mejorHistorico();
        }
        int limite = switch (vista.getValue() == null ? COMPLETA : vista.getValue()) {
            case INICIO -> Math.max(1, (int) Math.ceil(ultimo * .20));
            case MEJORAS -> Math.min(ultimo, Math.max(10, ultimaMejora + Math.max(5, (int) Math.ceil(ultimo * .04))));
            default -> ultimo;
        };
        for (RegistroIteracion r : historial) {
            if (r.iteracion() > limite) break;
            visibles++;
            min = Math.min(min, r.mejorHistorico());
            max = Math.max(max, r.mejorHistorico());
        }
        // La primera lectura puede partir de infinito y siempre se cuenta como una mejora.
        int salto = Math.max(1, (int) Math.ceil(visibles / (double) LIMITE_PUNTOS));
        List<XYChart.Data<Number, Number>> puntos = new ArrayList<>();
        int indice = 0;
        RegistroIteracion puntoFinal = null;
        for (RegistroIteracion r : historial) {
            if (r.iteracion() > limite) break;
            if (indice % salto == 0) puntos.add(new XYChart.Data<>(r.iteracion(), r.mejorHistorico()));
            indice++;
            puntoFinal = r;
        }
        if (puntoFinal != null && (puntos.isEmpty()
                || puntos.get(puntos.size() - 1).getXValue().intValue() != puntoFinal.iteracion())) {
            puntos.add(new XYChart.Data<>(puntoFinal.iteracion(), puntoFinal.mejorHistorico()));
        }
        serie.getData().setAll(puntos);
        List<XYChart.Data<Number, Number>> puntosMejora = new ArrayList<>();
        int saltoMejora = Math.max(1, (int) Math.ceil(avances.size() / 28.0));
        for (int i=0; i<avances.size(); i+=saltoMejora) {
            RegistroIteracion r = avances.get(i);
            if (r.iteracion() <= limite) puntosMejora.add(new XYChart.Data<>(r.iteracion(), r.mejorHistorico()));
        }
        hitos.getData().setAll(puntosMejora);
        double margen = Math.max(0.01, (max - min) * 0.12);
        double inferior = Math.max(0, min - margen);
        double superior = max + margen;
        escalaEjes(0, Math.max(5, limite), inferior, superior);

        RegistroIteracion finalReal = historial.get(historial.size() - 1);
        detalle.setText(String.format(Locale.ROOT,
                "Mejor: %,.4f XY  ·  %d mejora(s)  ·  última: iteración %d  ·  puntos azules = mejoras",
                finalReal.mejorHistorico(), mejoras, ultimaMejora));
    }

    private void escalaEjes(double xmin, double xmax, double ymin, double ymax) {
        ejeX.setLowerBound(xmin);
        ejeX.setUpperBound(xmax);
        ejeX.setTickUnit(Math.max(1, Math.ceil((xmax - xmin) / 5)));
        ejeY.setLowerBound(ymin);
        ejeY.setUpperBound(ymax);
        double paso = Math.max(0.001, (ymax - ymin) / 5);
        decimalesEjeY = paso < 0.1 ? 2 : (paso < 2 ? 1 : 0);
        ejeY.setTickUnit(paso);
    }
}
