package mx.unam.tsp.interfaz;

import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.stage.Modality;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.Screen;
import mx.unam.tsp.datos.CatalogoDatasets;
import mx.unam.tsp.datos.LectorCoordenadas;
import mx.unam.tsp.exportacion.ExportadorEjecucion;
import mx.unam.tsp.modelo.ConfiguracionACO;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.RegistroIteracion;
import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.modelo.SeleccionInicio;
import mx.unam.tsp.servicio.ServicioOptimizacion;

import java.nio.file.Path;
import java.util.Locale;

/** Aplicación de escritorio Fase 4: interfaz real sobre el motor ACO verificado en Fase 3. */
public final class MainApp extends Application {
    private final ServicioOptimizacion servicio = new ServicioOptimizacion();
    private final SeleccionadorOrigenAleatorio selectorOrigen = new SeleccionadorOrigenAleatorio();
    private final ComboBox<CatalogoDatasets> datasetSelector = new ComboBox<>();
    private final CheckBox inicioAleatorio = new CheckBox("Elegir ciudad al azar");
    private final Spinner<Integer> ciudadSelector = new Spinner<>();
    private final CheckBox hormigasIgualN = new CheckBox("H = N (ciudades)");
    private final TextField hormigas = campo("50");
    private final TextField iteraciones = campo("500");
    private final TextField alfa = campo("1.0");
    private final TextField beta = campo("5.0");
    private final TextField rho = campo("0.5");
    private final TextField q = campo("100");
    private final TextField semilla = campo("42");
    private final Button ejecutar = new Button("▶  INICIAR OPTIMIZACIÓN");
    private final Button detener = new Button("■  Detener");
    private final Button exportar = new Button("GUARDAR RESULTADOS");
    private final Button copiarRuta = new Button("Copiar ruta");
    private final Button botonAnalisis = new Button("ANÁLISIS");
    private final Button botonPresentacion = new Button("EXPOSICIÓN");
    private final Label etiquetaNavegacion = new Label("ACO clásico  ·  3 instancias  ·  Datos XY");
    private final Label estado = new Label("LISTO");
    private final Label descripcionDataset = new Label("Esperando conjunto de ciudades");
    private final Label distancia = new Label("—");
    private final Label tiempo = new Label("—");
    private final Label totalIteraciones = new Label("0 / 0");
    private final Label origen = new Label("—");
    private final Label comparacion = new Label("—");
    private final Label mejoraPorcentaje = new Label("—");
    private final Label avisoHormigas = new Label("Carga alta: más de 1,000 hormigas puede aumentar el tiempo de cálculo.");
    private final Label parametrosUsados = new Label("Aún no se ha ejecutado ACO");
    private final Label estadoEjecucion = new Label("Sin ejecución");
    private final Label rutaEstado = new Label("Ruta no calculada");
    private final Label archivoGuardado = new Label("Sin archivos exportados");
    private final TextArea textoRuta = new TextArea();
    private final ProgressBar barra = new ProgressBar(0);
    private final PanelMapa mapa = new PanelMapa();
    private final PanelConvergencia convergencia = new PanelConvergencia();

    private Dataset dataset;
    private ResultadoACO ultimoResultado;
    private Task<ResultadoACO> tareaActual;
    private boolean exportando;
    private HBox panelesPrincipales;
    private VBox columnaConfiguracion;
    private VBox columnaCentral;
    private VBox tarjetaRuta;
    private Stage ventanaPrincipal;
    private boolean presentacionActiva;

    private static TextField campo(String valor) {
        TextField campo = new TextField(valor);
        campo.getStyleClass().add("input-field");
        campo.setMaxWidth(Double.MAX_VALUE);
        return campo;
    }

    @Override public void start(Stage stage) {
        BorderPane contenedor = new BorderPane();
        contenedor.getStyleClass().add("app-root");
        ventanaPrincipal = stage;
        contenedor.setTop(new VBox(cabecera(), barraNavegacion()));
        panelesPrincipales = new HBox(12);
        panelesPrincipales.setPadding(new Insets(12,14,11,14));
        columnaConfiguracion = configuracion();
        columnaConfiguracion.setPrefWidth(290);
        columnaConfiguracion.setMinWidth(265);
        columnaCentral = centro();
        HBox.setHgrow(columnaCentral,Priority.ALWAYS);
        columnaCentral.setMinWidth(0);
        VBox derecha = resultados();
        derecha.setPrefWidth(360);
        derecha.setMinWidth(330);
        panelesPrincipales.getChildren().addAll(columnaConfiguracion,columnaCentral,derecha);
        contenedor.setCenter(panelesPrincipales);
        contenedor.setBottom(pie());
        // No usar 1570x920 fijos: exceden la zona útil de varias laptops.
        // Inicializar dentro del área visible (sin invadir barra de tareas).
        Rectangle2D area = Screen.getPrimary().getVisualBounds();
        double anchoInicial = Math.min(1420, Math.max(850, area.getWidth() - 75));
        double altoInicial = Math.min(840, Math.max(560, area.getHeight() - 80));
        Scene scene = new Scene(contenedor, anchoInicial, altoInicial, Color.web("#030714"));
        var url=MainApp.class.getResource("/estilos/sistema-tsp.css");
        if(url!=null) scene.getStylesheets().add(url.toExternalForm());
        stage.setTitle("SistemaTSP — La Última Neurona");
        var icono = MainApp.class.getResource("/estilos/logo_tsp.png");
        if (icono != null) stage.getIcons().add(new Image(icono.toExternalForm()));
        stage.setMinWidth(Math.min(1100, Math.max(850, area.getWidth() - 25)));
        stage.setMinHeight(Math.min(640, Math.max(540, area.getHeight() - 25)));
        stage.setScene(scene);
        stage.show();
        stage.centerOnScreen();
        datasetSelector.getItems().setAll(CatalogoDatasets.values());
        datasetSelector.setOnAction(e -> cargarDataset());
        datasetSelector.getSelectionModel().select(CatalogoDatasets.WG59);
        cargarDataset();
        inicioAleatorio.selectedProperty().addListener((o,a,b) -> ciudadSelector.setDisable(b || servicio.estaActivo()));
        hormigas.textProperty().addListener((o,anterior,actual) -> actualizarAvisoHormigas());
        hormigasIgualN.selectedProperty().addListener((o,a,b) -> actualizarAvisoHormigas());
        actualizarAvisoHormigas();
        hormigasIgualN.selectedProperty().addListener((o,a,b) -> hormigas.setDisable(b || servicio.estaActivo()));
        ejecutar.setOnAction(e -> ejecutarACO());
        detener.setOnAction(e -> {servicio.solicitarCancelacion();detener.setDisable(true); estado.setText("CANCELANDO…"); actualizarColorEstado("run-state-cancelled");});
        exportar.setOnAction(e -> guardarResultado());
        copiarRuta.setOnAction(e -> {
            if(ultimoResultado==null || !ultimoResultado.tieneRuta()) return;
            ClipboardContent c = new ClipboardContent();
            c.putString(ultimoResultado.mejorRuta().secuenciaVisible());
            Clipboard.getSystemClipboard().setContent(c);
            rutaEstado.setText("Secuencia copiada al portapapeles");
        });
        detener.setDisable(true);exportar.setDisable(true);copiarRuta.setDisable(true);
        stage.setOnCloseRequest(e -> servicio.solicitarCancelacion());
    }

    private HBox cabecera() {
        VBox titulo = new VBox(3);
        Label nombre = new Label("SISTEMA TSP  /  LA ÚLTIMA NEURONA");
        nombre.getStyleClass().add("brand-title");
        Label subtitulo = new Label("Metaheurísticas aplicadas al TSP");
        subtitulo.getStyleClass().add("brand-subtitle");
        titulo.getChildren().addAll(nombre,subtitulo);
        Label version = new Label("ACO  ·  ANT SYSTEM   |   v0.6.1");
        version.getStyleClass().add("header-badge");
        Button ayuda = new Button("Acerca del proyecto");
        ayuda.getStyleClass().add("button-subtle");
        ayuda.setOnAction(e -> {
            Alert dialogo = new Alert(Alert.AlertType.INFORMATION);
            dialogo.setTitle("Acerca de La Última Neurona");
            dialogo.setHeaderText("SistemaTSP — La Última Neurona");
            dialogo.setContentText("Equipo: La Última Neurona. Proyecto académico de Estructura de Datos. Resuelve el TSP con Ant System "
                    + "(ACO desarrollado desde cero), distancias euclidianas XY, tres datasets CITIES, "
                    + "convergencia por iteración y reportes reproducibles. ACO no garantiza el óptimo.");
            dialogo.showAndWait();
        });
        HBox cabecera = new HBox(20,titulo,version,ayuda);
        cabecera.getStyleClass().add("app-header");
        cabecera.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titulo,Priority.ALWAYS);
        var icono = MainApp.class.getResource("/estilos/logo_tsp.png");
        if (icono != null) {
            ImageView marca = new ImageView(new Image(icono.toExternalForm()));
            marca.setFitWidth(48);
            marca.setFitHeight(48);
            marca.setPreserveRatio(true);
            cabecera.getChildren().add(0, marca);
        }
        return cabecera;
    }

    /** Navegación real: optimización, análisis completo y pantalla para exposición. */
    private HBox barraNavegacion() {
        Label activo = new Label("OPTIMIZACIÓN");
        activo.getStyleClass().add("nav-active");
        botonAnalisis.getStyleClass().add("nav-button");
        botonPresentacion.getStyleClass().add("nav-button");
        botonAnalisis.setOnAction(e -> abrirAnalisis());
        botonPresentacion.setOnAction(e -> alternarPresentacion());
        etiquetaNavegacion.getStyleClass().add("nav-context");
        HBox barra = new HBox(12, activo, botonAnalisis, botonPresentacion, etiquetaNavegacion);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.getStyleClass().add("nav-bar");
        HBox.setHgrow(etiquetaNavegacion, Priority.ALWAYS);
        etiquetaNavegacion.setMaxWidth(Double.MAX_VALUE);
        return barra;
    }

    /** Oculta controles secundarios, no datos; el mapa dispone de más espacio. */
    private void alternarPresentacion() {
        presentacionActiva = !presentacionActiva;
        columnaConfiguracion.setVisible(!presentacionActiva);
        columnaConfiguracion.setManaged(!presentacionActiva);
        tarjetaRuta.setVisible(!presentacionActiva);
        tarjetaRuta.setManaged(!presentacionActiva);
        botonPresentacion.setText(presentacionActiva ? "SALIR DE EXPOSICIÓN" : "EXPOSICIÓN");
        botonPresentacion.getStyleClass().remove("nav-selected");
        if (presentacionActiva) botonPresentacion.getStyleClass().add("nav-selected");
        // El Canvas se reajusta al tamaño real del contenedor, sin bucles de crecimiento.
    }

    /** Vista académica ampliada: mantiene los puntos reales del historial, no interpola datos. */
    private void abrirAnalisis() {
        if (ultimoResultado == null || ultimoResultado.historial().isEmpty()) {
            Alert aviso = new Alert(Alert.AlertType.INFORMATION);
            aviso.initOwner(ventanaPrincipal);
            aviso.setTitle("Análisis de convergencia");
            aviso.setHeaderText("Todavía no hay una ejecución para analizar");
            aviso.setContentText("Ejecuta ACO al menos una iteración completa para consultar su convergencia.");
            aviso.showAndWait();
            return;
        }
        ResultadoACO resultado = ultimoResultado;
        Stage analisis = new Stage();
        analisis.initOwner(ventanaPrincipal);
        analisis.initModality(Modality.NONE);
        analisis.setTitle("Análisis de resultados — " + resultado.dataset());
        VBox contenido = new VBox(17);
        contenido.getStyleClass().add("analysis-root");
        contenido.setPadding(new Insets(24));
        Label titulo = new Label("ANÁLISIS DE CONVERGENCIA  /  " + resultado.dataset());
        titulo.getStyleClass().add("analysis-title");
        Label descripcion = new Label("Historial real por iteración  ·  Ant System  ·  Distancia euclidiana XY"
                + (resultado.estado() == ResultadoACO.Estado.CANCELADO ? "  ·  EJECUCIÓN PARCIAL" : ""));
        descripcion.getStyleClass().add("brand-subtitle");
        HBox tarjetas = new HBox(14,
                metricaAnalisis("MEJOR COSTO", formatear(resultado.mejorRuta().distanciaTotal()) + " XY"),
                metricaAnalisis("ITERACIONES", Integer.toString(resultado.iteracionesRealizadas())),
                metricaAnalisis("CIUDAD DE INICIO", Integer.toString(resultado.ciudadInicialVisible())),
                metricaAnalisis("TIEMPO", String.format(Locale.ROOT, "%.2f s", resultado.tiempoTotalMs()/1000.0)));
        for (var tarjeta : tarjetas.getChildren()) HBox.setHgrow(tarjeta, Priority.ALWAYS);
        PanelConvergencia ampliada = new PanelConvergencia();
        ampliada.getStyleClass().add("analysis-chart");
        ampliada.cargar(resultado.historial());
        ampliada.setPrefHeight(490);
        VBox.setVgrow(ampliada, Priority.ALWAYS);
        Label nota = new Label("La curva representa el mejor costo acumulado. Una sección horizontal indica que no hubo una nueva mejor solución.");
        nota.getStyleClass().add("hint-label");
        nota.setWrapText(true);
        contenido.getChildren().addAll(titulo, descripcion, tarjetas, ampliada, nota);
        Rectangle2D area = Screen.getPrimary().getVisualBounds();
        Scene escena = new Scene(contenido, Math.min(1120, area.getWidth()-70), Math.min(760, area.getHeight()-70));
        var css = MainApp.class.getResource("/estilos/sistema-tsp.css");
        if (css != null) escena.getStylesheets().add(css.toExternalForm());
        analisis.setScene(escena);
        analisis.show();
    }

    private static VBox metricaAnalisis(String rotulo, String valor) {
        Label etiqueta = new Label(rotulo);
        etiqueta.getStyleClass().add("kpi-caption");
        Label cifra = new Label(valor);
        cifra.getStyleClass().add("kpi-value");
        VBox tarjeta = new VBox(8, etiqueta, cifra);
        tarjeta.getStyleClass().add("analysis-kpi");
        tarjeta.setPadding(new Insets(15));
        tarjeta.setMaxWidth(Double.MAX_VALUE);
        return tarjeta;
    }

    /** Parámetros esenciales siempre visibles; avanzados desplegables para liberar altura. */
    private VBox configuracion() {
        VBox contenido = new VBox(11);
        contenido.getStyleClass().add("sidebar");
        contenido.setPadding(new Insets(16));
        Label titulo = encabezado("01", "CONFIGURACIÓN ACO");
        datasetSelector.setMaxWidth(Double.MAX_VALUE);
        descripcionDataset.getStyleClass().add("muted-label");
        ciudadSelector.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 59, 1));
        ciudadSelector.setEditable(false);
        ciudadSelector.setMaxWidth(Double.MAX_VALUE);
        ejecutar.getStyleClass().add("button-primary");
        ejecutar.setMaxWidth(Double.MAX_VALUE);
        detener.getStyleClass().add("button-danger-outline");
        detener.setMaxWidth(Double.MAX_VALUE);

        VBox origenConfig = new VBox(9, etiqueta("CONJUNTO DE DATOS"), datasetSelector,
                descripcionDataset, separador(), etiqueta("CIUDAD INICIAL"),
                ciudadSelector, inicioAleatorio);
        contenido.getChildren().addAll(titulo, origenConfig, separador(), etiqueta("EJECUCIÓN"));

        GridPane esenciales = new GridPane();
        esenciales.setHgap(8);
        esenciales.setVgap(9);
        int fila = 0;
        fila = agregarCampo(esenciales, fila, "Hormigas", hormigas);
        esenciales.add(hormigasIgualN, 0, fila++, 2, 1);
        agregarCampo(esenciales, fila, "Iteraciones", iteraciones);
        esenciales.getColumnConstraints().addAll(
                new javafx.scene.layout.ColumnConstraints(106),
                new javafx.scene.layout.ColumnConstraints(116));
        avisoHormigas.getStyleClass().add("load-warning");
        avisoHormigas.setWrapText(true);
        avisoHormigas.setVisible(false);
        avisoHormigas.setManaged(false);
        contenido.getChildren().addAll(esenciales, avisoHormigas);

        GridPane avanzados = new GridPane();
        avanzados.setHgap(8);
        avanzados.setVgap(9);
        int a = 0;
        a = agregarCampo(avanzados, a, "Alfa  α", alfa);
        a = agregarCampo(avanzados, a, "Beta  β", beta);
        a = agregarCampo(avanzados, a, "Evaporación ρ", rho);
        a = agregarCampo(avanzados, a, "Depósito Q", q);
        agregarCampo(avanzados, a, "Semilla", semilla);
        avanzados.getColumnConstraints().addAll(
                new javafx.scene.layout.ColumnConstraints(98),
                new javafx.scene.layout.ColumnConstraints(115));
        TitledPane panelAvanzado = new TitledPane("PARÁMETROS AVANZADOS  ·  α β ρ Q", avanzados);
        panelAvanzado.getStyleClass().add("advanced-accordion");
        panelAvanzado.setExpanded(false);
        panelAvanzado.setAnimated(false);
        contenido.getChildren().add(panelAvanzado);

        // Las acciones quedan fuera del ScrollPane: incluso con el acordeón
        // abierto permanecen disponibles para detener o iniciar el algoritmo.
        VBox botones = new VBox(9, ejecutar, detener);
        botones.getStyleClass().add("sidebar-actions");
        botones.setPadding(new Insets(12, 15, 15, 15));
        ScrollPane desplazamiento = new ScrollPane(contenido);
        desplazamiento.setFitToWidth(true);
        desplazamiento.getStyleClass().add("scroll-transparent");
        desplazamiento.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox wrapper = new VBox(0, desplazamiento, botones);
        VBox.setVgrow(desplazamiento, Priority.ALWAYS);
        wrapper.setMaxWidth(305);
        wrapper.setMinHeight(0);
        return wrapper;
    }

    private VBox centro() {
        VBox central=new VBox(12);
        VBox.setVgrow(mapa,Priority.ALWAYS);
        tarjetaRuta=new VBox(8);
        tarjetaRuta.getStyleClass().add("panel-card");
        tarjetaRuta.setPadding(new Insets(14,17,14,17));
        Label cabecera=encabezado("02","SECUENCIA DEL MEJOR RECORRIDO");
        rutaEstado.getStyleClass().add("hint-label");
        textoRuta.setEditable(false);
        textoRuta.setWrapText(true);
        textoRuta.setPrefRowCount(2);
        textoRuta.setPrefHeight(66);
        textoRuta.setMinHeight(58);
        textoRuta.getStyleClass().add("route-box");
        copiarRuta.getStyleClass().add("button-subtle");
        HBox footerRuta=new HBox(10,rutaEstado,copiarRuta);
        HBox.setHgrow(rutaEstado,Priority.ALWAYS);
        footerRuta.setAlignment(Pos.CENTER_LEFT);
        tarjetaRuta.getChildren().addAll(cabecera,textoRuta,footerRuta);
        central.getChildren().addAll(mapa,tarjetaRuta);
        return central;
    }

    /** Dashboard científico: costo y KPIs visibles, convergencia con espacio propio. */
    private VBox resultados() {
        VBox resumenFijo = new VBox(7);
        resumenFijo.getStyleClass().addAll("sidebar", "result-summary-card");
        resumenFijo.setPadding(new Insets(15, 16, 13, 16));
        distancia.getStyleClass().add("metric-large");
        estadoEjecucion.getStyleClass().addAll("metric-status", "metric-small");
        HBox cabeza = new HBox(10, encabezado("03", "RESULTADOS ACO"), estadoEjecucion);
        cabeza.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(cabeza.getChildren().get(0), Priority.ALWAYS);
        Label unidad = etiqueta("Distancia euclidiana · unidades XY, no kilómetros");
        comparacion.getStyleClass().add("muted-label");
        comparacion.setWrapText(true);
        resumenFijo.getChildren().addAll(cabeza, etiqueta("MEJOR DISTANCIA ENCONTRADA"),
                distancia, unidad, comparacion);

        HBox filaSuperior = new HBox(9,
                indicador("MEJORA VS. NN", mejoraPorcentaje, "kpi-neon"),
                indicador("TIEMPO", tiempo, "kpi-cyan"));
        HBox filaInferior = new HBox(9,
                indicador("ITERACIONES", totalIteraciones, ""),
                indicador("ORIGEN", origen, ""));
        VBox indicadores = new VBox(9, filaSuperior, filaInferior);

        VBox grafica = new VBox(8);
        grafica.getStyleClass().addAll("panel-card", "convergence-card");
        grafica.setPadding(new Insets(12, 12, 9, 12));
        Button verParametros = new Button("Ver parámetros");
        verParametros.getStyleClass().add("button-quiet");
        verParametros.setOnAction(e -> {
            Alert dialogo = new Alert(Alert.AlertType.INFORMATION);
            dialogo.initOwner(ventanaPrincipal);
            dialogo.setTitle("Configuración de la ejecución");
            dialogo.setHeaderText("Parámetros ACO utilizados");
            dialogo.setContentText(parametrosUsados.getText());
            dialogo.showAndWait();
        });
        HBox utilidades = new HBox(verParametros);
        utilidades.setAlignment(Pos.CENTER_RIGHT);
        convergencia.setMinHeight(185);
        convergencia.setPrefHeight(280);
        VBox.setVgrow(convergencia, Priority.ALWAYS);
        grafica.getChildren().addAll(utilidades, convergencia);
        VBox.setVgrow(grafica, Priority.ALWAYS);

        VBox archivos = new VBox(7);
        archivos.getStyleClass().addAll("panel-card", "exports-card");
        archivos.setPadding(new Insets(11, 13, 11, 13));
        exportar.getStyleClass().add("button-secondary");
        exportar.setMaxWidth(Double.MAX_VALUE);
        archivoGuardado.getStyleClass().add("hint-label");
        archivoGuardado.setWrapText(true);
        archivos.getChildren().addAll(encabezado("04", "EVIDENCIAS Y EXPORTACIÓN"), exportar, archivoGuardado);

        // Costo, KPIs y exportación permanecen fijos. Solo la gráfica
        // se desplaza cuando la ventana no ofrece altura suficiente.
        ScrollPane desplazamiento = new ScrollPane(grafica);
        desplazamiento.setFitToWidth(true);
        desplazamiento.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        desplazamiento.getStyleClass().add("scroll-transparent");
        desplazamiento.setMinHeight(100);
        desplazamiento.setMaxWidth(380);
        VBox wrapper = new VBox(9, resumenFijo, indicadores, desplazamiento, archivos);
        VBox.setVgrow(desplazamiento, Priority.ALWAYS);
        wrapper.setMinWidth(0);
        wrapper.setMinHeight(0);
        return wrapper;
    }

    private static VBox indicador(String titulo, Label valor, String clase) {
        Label etiqueta = new Label(titulo);
        etiqueta.getStyleClass().add("kpi-caption");
        valor.getStyleClass().add("dashboard-kpi-value");
        if (!clase.isEmpty()) valor.getStyleClass().add(clase);
        valor.setWrapText(false);
        VBox tarjeta = new VBox(3, etiqueta, valor);
        tarjeta.getStyleClass().add("dashboard-kpi");
        tarjeta.setPadding(new Insets(10, 12, 10, 12));
        tarjeta.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(tarjeta, Priority.ALWAYS);
        return tarjeta;
    }

    private static void agregarPar(GridPane tabla,int fila,String titulo,Label dato) {
        Label l=etiqueta(titulo);
        dato.getStyleClass().add("metric-small");
        tabla.add(l,0,fila);tabla.add(dato,1,fila);
    }
    private static int agregarCampo(GridPane tabla,int fila,String titulo,TextField valor) {
        tabla.add(etiqueta(titulo),0,fila);
        tabla.add(valor,1,fila);
        return fila+1;
    }
    private static Label etiqueta(String texto) {
        Label l=new Label(texto);l.getStyleClass().add("form-label");return l;
    }
    private static Label encabezado(String numero,String texto) {
        Label l=new Label(numero+"   "+texto);l.getStyleClass().add("section-heading");return l;
    }
    private static javafx.scene.control.Separator separador() {return new javafx.scene.control.Separator();}

    private HBox pie() {
        estado.getStyleClass().add("status-label");
        barra.setPrefWidth(190);
        Label nota=new Label("WG59  ·  USCAP  ·  SGB128   |   ACO desde cero");
        nota.getStyleClass().add("muted-label");
        HBox pie=new HBox(13,estado,barra,nota);
        pie.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(nota,Priority.ALWAYS);
        pie.getStyleClass().add("app-footer");
        return pie;
    }

    private void cargarDataset() {
        if(servicio.estaActivo()) return;
        limpiarResultado();
        CatalogoDatasets elegido=datasetSelector.getValue();
        if(elegido==null) return;
        try {
            Dataset nuevo=LectorCoordenadas.cargar(Path.of("datos"),elegido);
            dataset=nuevo;
            ciudadSelector.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1,nuevo.cantidad(),1));
            descripcionDataset.setText(nuevo.cantidad()+" ciudades · coordenadas XY originales");
            actualizarAvisoHormigas();
            mapa.mostrar(nuevo,null,1);
            estado.setText("DATOS CARGADOS"); actualizarColorEstado("run-state-complete");
        } catch(Exception ex) {
            dataset=null;mapa.mostrar(null,null,1);
            descripcionDataset.setText("No se pudieron cargar los datos");
            estado.setText("ERROR DE DATOS"); actualizarColorEstado("run-state-error");
            ejecutar.setDisable(true);
            error("No se pudo cargar el dataset",ex);
        }
        ejecutar.setDisable(dataset==null);
    }

    private void limpiarResultado() {
        ultimoResultado=null;
        distancia.setText("—");tiempo.setText("—");totalIteraciones.setText("0 / 0");
        origen.setText("—");estadoEjecucion.setText("Sin ejecución"); actualizarColorEstado(null);
        comparacion.setText("—");mejoraPorcentaje.setText("—");parametrosUsados.setText("Aún no se ha ejecutado ACO");
        textoRuta.clear();rutaEstado.setText("Ruta no calculada");
        archivoGuardado.setText("Sin archivos exportados");
        exportar.setDisable(true);copiarRuta.setDisable(true);barra.setProgress(0);
        convergencia.limpiar();
    }

    private void actualizarAvisoHormigas() {
        int cantidad = -1;
        if (hormigasIgualN.isSelected() && dataset != null) cantidad = dataset.cantidad();
        else if (!hormigasIgualN.isSelected()) {
            try { cantidad = Integer.parseInt(hormigas.getText().trim()); }
            catch (NumberFormatException ignorada) { cantidad = -1; }
        }
        boolean mostrar = cantidad > 1000;
        avisoHormigas.setVisible(mostrar);
        avisoHormigas.setManaged(mostrar);
    }

    private ConfiguracionACO leerConfiguracion() {
        if (dataset == null) throw new IllegalArgumentException("Selecciona primero un dataset válido");
        return ParametrosFormulario.interpretar(dataset.cantidad(), inicioAleatorio.isSelected(),
                ciudadSelector.getValue(), hormigasIgualN.isSelected(), hormigas.getText(),
                iteraciones.getText(), alfa.getText(), beta.getText(), rho.getText(),
                q.getText(), semilla.getText());
    }

    private void ejecutarACO() {
        if(servicio.estaActivo() || exportando || dataset==null) return;
        final ConfiguracionACO config;
        try {
            ConfiguracionACO solicitada = leerConfiguracion();
            if (solicitada.inicio().modo() == SeleccionInicio.Modo.ALEATORIO) {
                // La semilla escrita por el usuario sigue controlando las hormigas.
                // Elegimos un origen nuevo para la GUI y lo registramos en la configuración.
                int ciudadElegida = selectorOrigen.elegir(dataset.nombre(), dataset.cantidad());
                config = new ConfiguracionACO(solicitada.hormigas(), solicitada.iteraciones(),
                        solicitada.alfa(), solicitada.beta(), solicitada.rho(), solicitada.q(),
                        solicitada.semilla(), SeleccionInicio.aleatorioElegido(ciudadElegida));
            } else {
                config = solicitada;
            }
        } catch (RuntimeException e) {
            error("Revisa los parámetros ACO",new IllegalArgumentException(
                    "Introducir números válidos (decimal con punto). " + e.getMessage(),e));
            return;
        }
        limpiarResultado();
        mapa.mostrar(dataset,null,config.inicio().numeroVisible());
        bloquearControles(true);
        estado.setText("OPTIMIZANDO…"); actualizarColorEstado("run-state-running");
        estadoEjecucion.setText("Ejecutando");
        origen.setText("Ciudad " + config.inicio().numeroVisible()
                + (config.inicio().modo() == SeleccionInicio.Modo.ALEATORIO_ELEGIDO ? " · azar" : ""));
        Task<ResultadoACO> tarea=servicio.preparar(dataset,config,r -> progreso(r,config));
        tareaActual=tarea;
        tarea.setOnSucceeded(e -> {
            servicio.finalizar();
            bloquearControles(false);
            ResultadoACO resultado=tarea.getValue();
            if(resultado!=null) mostrarResultado(resultado);
        });
        tarea.setOnFailed(e -> {
            servicio.finalizar();bloquearControles(false);
            limpiarResultado();mapa.mostrar(dataset,null,ciudadSelector.getValue());
            estado.setText("ERROR");estadoEjecucion.setText("Error"); actualizarColorEstado("run-state-error");
            error("Error al ejecutar ACO",tarea.getException());
        });
        Thread hilo = new Thread(tarea,"tsp-motor-aco");
        hilo.setDaemon(true);
        hilo.start();
    }

    private void progreso(RegistroIteracion registro, ConfiguracionACO config) {
        if(!servicio.estaActivo()) return;
        barra.setProgress(registro.iteracion()/(double)config.iteraciones());
        totalIteraciones.setText(registro.iteracion()+" / "+config.iteraciones());
        distancia.setText(formatear(registro.mejorHistorico()));
        tiempo.setText(String.format(Locale.ROOT,"%.2f s",registro.tiempoAcumuladoMs()/1000.0));
        convergencia.agregar(registro);
    }

    private void mostrarResultado(ResultadoACO resultado) {
        ultimoResultado=resultado.tieneRuta()?resultado:null;
        estado.setText(resultado.estado()==ResultadoACO.Estado.COMPLETADO?"COMPLETADO":"CANCELADO");
        estadoEjecucion.setText(resultado.estado()==ResultadoACO.Estado.COMPLETADO?"Completado":"Cancelado (parcial)");
        actualizarColorEstado(resultado.estado()==ResultadoACO.Estado.COMPLETADO
                ? "run-state-complete" : "run-state-cancelled");
        tiempo.setText(String.format(Locale.ROOT,"%.2f s",resultado.tiempoTotalMs()/1000.0));
        totalIteraciones.setText(resultado.iteracionesRealizadas()+" / "+resultado.configuracion().iteraciones());
        origen.setText("Ciudad " + resultado.ciudadInicialVisible()
                + (resultado.configuracion().inicio().modo() == SeleccionInicio.Modo.ALEATORIO_ELEGIDO
                ? " · azar" : ""));
        var c = resultado.configuracion();
        parametrosUsados.setText(String.format(Locale.ROOT,
                "Parámetros: H=%d  ·  α=%.2f  β=%.2f  ρ=%.2f  Q=%.0f  ·  semilla=%d",
                c.hormigas(), c.alfa(), c.beta(), c.rho(), c.q(), c.semilla()));
        barra.setProgress(resultado.iteracionesRealizadas()/(double)resultado.configuracion().iteraciones());
        convergencia.cargar(resultado.historial());
        if(resultado.tieneRuta()) {
            distancia.setText(formatear(resultado.mejorRuta().distanciaTotal()));
            textoRuta.setText(resultado.mejorRuta().secuenciaVisible());
            rutaEstado.setText("Circuito cerrado · "+resultado.mejorRuta().cantidadCiudades()+" ciudades únicas");
            mapa.mostrar(dataset,resultado.mejorRuta(),resultado.ciudadInicialVisible());
            double nn=resultado.referenciaVecinoMasCercano();
            double mejora = nn > 0 ? 100 * (nn - resultado.mejorRuta().distanciaTotal()) / nn : 0;
            mejoraPorcentaje.setText(nn > 0 ? String.format(Locale.ROOT, "%+.2f%%", mejora) : "—");
            comparacion.setText(nn > 0 ? String.format(Locale.ROOT,
                    "Referencia vecino más cercano: %,.4f XY", nn) : "Vecino más cercano: costo 0");
            exportar.setDisable(false);copiarRuta.setDisable(false);
        } else {
            mapa.mostrar(dataset,null,resultado.ciudadInicialVisible());
            rutaEstado.setText("Cancelado antes de completar la primera iteración. No hay ruta para exportar.");
            distancia.setText("—");
        }
    }

    private void bloquearControles(boolean trabajando) {
        datasetSelector.setDisable(trabajando);
        inicioAleatorio.setDisable(trabajando);
        ciudadSelector.setDisable(trabajando || inicioAleatorio.isSelected());
        hormigasIgualN.setDisable(trabajando);
        hormigas.setDisable(trabajando || hormigasIgualN.isSelected());
        for(TextField f:new TextField[]{iteraciones,alfa,beta,rho,q,semilla}) f.setDisable(trabajando);
        ejecutar.setDisable(trabajando || dataset==null);
        // Durante una optimización no se puede ocultar accidentalmente el botón Detener.
        botonPresentacion.setDisable(trabajando);
        detener.setDisable(!trabajando);
        exportar.setDisable(trabajando || exportando || ultimoResultado==null);
        copiarRuta.setDisable(trabajando || ultimoResultado==null);
    }

    private void guardarResultado() {
        if(exportando || servicio.estaActivo() || ultimoResultado==null || dataset==null) return;
        ResultadoACO resultado=ultimoResultado;
        Dataset datos=dataset;
        exportando=true;
        bloquearControles(true);
        detener.setDisable(true);
        archivoGuardado.setText("Guardando TXT, CSV y PNG…");
        Task<Path> tarea=new Task<>() {
            @Override protected Path call() throws Exception {
                return ExportadorEjecucion.guardar(Path.of("resultados","ejecuciones_gui"),datos,resultado);
            }
        };
        tarea.setOnSucceeded(e -> {
            exportando=false;
            bloquearControles(false);
            archivoGuardado.setText("Cuatro archivos guardados en: "+tarea.getValue().toAbsolutePath());
        });
        tarea.setOnFailed(e -> {
            exportando=false;
            bloquearControles(false);
            archivoGuardado.setText("No se pudieron guardar los archivos");
            error("Error al exportar",tarea.getException());
        });
        Thread hilo=new Thread(tarea,"tsp-exportacion");hilo.setDaemon(true);hilo.start();
    }

    /** El color de estado es exclusivamente presentación: no afecta el resultado ACO. */
    private void actualizarColorEstado(String clase) {
        for (Label etiqueta : new Label[]{estado, estadoEjecucion}) {
            etiqueta.getStyleClass().removeAll("run-state-running", "run-state-complete",
                    "run-state-cancelled", "run-state-error");
            if (clase != null) etiqueta.getStyleClass().add(clase);
        }
    }

    private static String formatear(double costo) {return String.format(Locale.ROOT,"%,.4f",costo);}
    private void error(String titulo,Throwable ex) {
        Alert alerta=new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Sistema TSP");
        alerta.setHeaderText(titulo);
        alerta.setContentText(ex==null?"Error desconocido":ex.getMessage());
        alerta.showAndWait();
    }

    public static void main(String[] args) {launch(args);}
}
