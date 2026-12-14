package mx.unam.tsp.interfaz;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import java.util.ArrayList;
import java.util.List;
import mx.unam.tsp.modelo.Ciudad;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.Ruta;
import mx.unam.tsp.visual.ProyeccionXY;

/** Mapa estrictamente XY: zoom, desplazamiento e inspección; nunca inventa mapas geográficos. */
public final class PanelMapa extends VBox {
    private final Canvas canvas = new Canvas(1, 1);
    private final StackPane superficie = new StackPane(canvas);
    private final Label resumen = new Label("Selecciona un dataset para visualizar sus ciudades.");
    private final Label detalle = new Label("Arrastra para desplazar · Rueda para zoom · Pasa sobre una ciudad");
    private final Label nivelZoom = new Label("100%");
    private final CheckBox etiquetas = new CheckBox("Índices");
    private final Tooltip tooltip = new Tooltip();
    private Dataset dataset;
    private Ruta ruta;
    private int ciudadInicial = 1;
    private double zoom = 1.0, desplazamientoX = 0, desplazamientoY = 0;
    private double ultimoX, ultimoY;

    public PanelMapa() {
        getStyleClass().add("panel-card");
        setSpacing(9);
        setPadding(new Insets(14));
        // CRÍTICO: Canvas NO debe participar en el cálculo del tamaño de StackPane.
        // Antes el layout medía el Canvas, lo agrandaba y volvía a medirlo,
        // provocando expansión progresiva y errores de RTTexture en JavaFX.
        canvas.setManaged(false);
        superficie.setMinSize(0, 0);
        superficie.setPrefSize(500, 410);
        superficie.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        setMinSize(0, 0);
        Label titulo = new Label("MAPA INTERACTIVO  /  MEJOR RECORRIDO");
        titulo.getStyleClass().add("section-heading");
        Button acercar = boton("+");
        Button alejar = boton("−");
        Button reset = boton("Ajustar ruta");
        etiquetas.setSelected(true);
        nivelZoom.getStyleClass().add("map-zoom-badge");
        etiquetas.getStyleClass().add("checkbox-compact");
        etiquetas.selectedProperty().addListener((o,a,b) -> dibujar());
        acercar.setOnAction(e -> { zoom = Math.min(12, zoom * 1.25); actualizarVista(); });
        alejar.setOnAction(e -> { zoom = Math.max(0.5, zoom / 1.25); actualizarVista(); });
        reset.setOnAction(e -> { zoom = 1; desplazamientoX = 0; desplazamientoY = 0; actualizarVista(); });
        HBox herramientas = new HBox(8, etiquetas, nivelZoom, acercar, alejar, reset);
        herramientas.setAlignment(Pos.CENTER_RIGHT);
        FlowPane cabecera = new FlowPane();
        cabecera.setHgap(13);
        cabecera.setVgap(5);
        cabecera.setAlignment(Pos.CENTER_LEFT);
        cabecera.getChildren().addAll(titulo, herramientas);
        superficie.getStyleClass().add("map-surface");
        VBox.setVgrow(superficie, Priority.ALWAYS);
        superficie.widthProperty().addListener((o,a,b) -> redimensionar());
        superficie.heightProperty().addListener((o,a,b) -> redimensionar());
        Tooltip.install(canvas,tooltip);
        canvas.setOnScroll(e -> { zoom = Math.max(0.5,Math.min(12,zoom * (e.getDeltaY()>0?1.13:0.89))); actualizarVista(); e.consume(); });
        canvas.setOnMousePressed(e -> { ultimoX=e.getX(); ultimoY=e.getY(); });
        canvas.setOnMouseDragged(e -> {
            desplazamientoX += e.getX()-ultimoX;
            desplazamientoY += e.getY()-ultimoY;
            ultimoX=e.getX(); ultimoY=e.getY();
            dibujar();
        });
        canvas.setOnMouseMoved(e -> inspeccionar(e.getX(),e.getY()));
        detalle.getStyleClass().add("hint-label");
        etiquetas.setTooltip(new Tooltip("Muestra índices cuando caben; acerca el mapa para ver más. Todas las ciudades están disponibles al pasar el cursor."));
        resumen.getStyleClass().add("muted-label");
        HBox leyenda = new HBox(14, leyenda("● Ciudades", "#00DFFF"),
                leyenda("━ Ruta ACO", "#4A9FFF"), leyenda("● Ciudad inicial", "#FFCA55"));
        leyenda.setAlignment(Pos.CENTER_LEFT);
        getChildren().addAll(cabecera, superficie, leyenda, resumen, detalle);
        redimensionar();
    }

    private static Label leyenda(String texto, String color) {
        Label label = new Label(texto);
        label.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 11px;");
        return label;
    }

    private Button boton(String texto) {
        Button b = new Button(texto);
        b.getStyleClass().add("button-subtle");
        return b;
    }

    public void mostrar(Dataset nuevoDataset, Ruta nuevaRuta, int inicioVisible) {
        // Al cargar un dataset o finalizar cualquier nueva optimización,
        // recuperar el encuadre completo; el zoom manual sigue disponible después.
        zoom=1; desplazamientoX=0; desplazamientoY=0;
        dataset=nuevoDataset;
        ruta=nuevaRuta;
        ciudadInicial=inicioVisible;
        resumen.setText(dataset == null ? "Sin datos cargados" :
                dataset.nombre() + " · " + dataset.cantidad() + " ciudades · "
                + (ruta == null ? "esperando cálculo" : "ruta de " + ruta.cantidadCiudades() + " ciudades, circuito cerrado"));
        actualizarVista();
    }

    private void actualizarVista() {
        nivelZoom.setText(String.format(java.util.Locale.ROOT, "%.0f%%", zoom * 100));
        dibujar();
    }

    private void redimensionar() {
        // Usar únicamente el espacio YA ASIGNADO al contenedor por el layout.
        // El lienzo es unmanaged, así que actualizarlo no cambia el tamaño solicitado
        // por su padre. Ignorar tamaños temporales de 0 durante la inicialización.
        double ancho = superficie.getWidth();
        double alto = superficie.getHeight();
        if (!Double.isFinite(ancho) || !Double.isFinite(alto)
                || ancho < 2 || alto < 2) return;
        // Salvaguarda adicional para no solicitar texturas gigantes por error.
        ancho = Math.min(ancho, 2048);
        alto = Math.min(alto, 2048);
        if (Math.abs(canvas.getWidth() - ancho) < 0.5
                && Math.abs(canvas.getHeight() - alto) < 0.5) return;
        canvas.setWidth(ancho);
        canvas.setHeight(alto);
        dibujar();
    }

    private ProyeccionXY proyeccion() {
        return new ProyeccionXY(dataset, canvas.getWidth(), canvas.getHeight(), 58,
                zoom, desplazamientoX, desplazamientoY);
    }

    private void dibujar() {
        GraphicsContext g=canvas.getGraphicsContext2D();
        double w=canvas.getWidth(),h=canvas.getHeight();
        if (w < 2 || h < 2) return;
        g.setFill(Color.web("#030919"));
        g.fillRect(0,0,w,h);
        g.setStroke(Color.web("#1C3153"));
        g.setLineWidth(0.65);
        for(int i=1;i<10;i++) {
            double x=w*i/10.0;g.strokeLine(x,0,x,h);
        }
        for(int i=1;i<8;i++) {
            double y=h*i/8.0;g.strokeLine(0,y,w,y);
        }
        // Orientación del plano XY; no se proyecta sobre un mapa geográfico.
        g.setFill(Color.web("#97AFD0"));
        g.setFont(Font.font(10));
        g.fillText("X  →", Math.max(7, w - 38), Math.max(15, h - 10));
        g.fillText("Y  ↑", 10, 18);
        if(dataset==null) {
            g.setFill(Color.web("#A5BEDF"));g.setFont(Font.font(17));
            g.fillText("Esperando dataset…",Math.max(10,w/2-80),h/2);
            return;
        }
        ProyeccionXY p=proyeccion();
        if(ruta!=null) {
            g.setStroke(Color.web("#4A9FFF"));g.setLineWidth(2.3);
            int[] orden=ruta.indices();
            for(int i=1;i<orden.length;i++) {
                Ciudad a=dataset.ciudades().get(orden[i-1]);
                Ciudad b=dataset.ciudades().get(orden[i]);
                g.strokeLine(p.x(a),p.y(a),p.x(b),p.y(b));
            }
            // Flechas dispersas para indicar el sentido de visita, evitando saturación.
            int paso = Math.max(4, orden.length / 10);
            for (int i = paso; i < orden.length; i += paso) {
                Ciudad a=dataset.ciudades().get(orden[i-1]);
                Ciudad b=dataset.ciudades().get(orden[i]);
                dibujarFlecha(g, p.x(a), p.y(a), p.x(b), p.y(b));
            }
        }
        // Primero dibujamos todos los nodos: aunque una etiqueta no quepa,
        // la ciudad y su ruta nunca desaparecen. Los índices se colocan aparte.
        for (Ciudad c : dataset.ciudades()) {
            boolean origen = c.numeroVisible() == ciudadInicial;
            double x = p.x(c), y = p.y(c), radio = origen ? 6.5 : 3.8;
            g.setFill(Color.web(origen ? "#FFCA55" : "#00DFFF"));
            g.fillOval(x-radio, y-radio, 2*radio, 2*radio);
            if (origen) {
                g.setStroke(Color.web("#FFCA55", 0.65));
                g.setLineWidth(1.4);
                g.strokeOval(x-10, y-10, 20, 20);
            }
        }
        if (etiquetas.isSelected()) {
            // Colisiones en píxeles de pantalla, no en coordenadas del dataset.
            // Con zoom se dispone de más espacio y aparecen más índices.
            // La ciudad inicial siempre tiene prioridad y el tooltip muestra
            // el índice exacto de cualquier ciudad, incluso si se ocultó su texto.
            List<double[]> ocupados = new ArrayList<>();
            Ciudad principal = ciudadInicial >= 1 && ciudadInicial <= dataset.cantidad()
                    ? dataset.ciudadPorNumero(ciudadInicial) : null;
            if (principal != null) dibujarIndice(g,p,principal,ocupados,true);
            for (Ciudad c : dataset.ciudades()) {
                if (c.numeroVisible() != ciudadInicial) {
                    dibujarIndice(g,p,c,ocupados,false);
                }
            }
        }
    }

    private void dibujarFlecha(GraphicsContext g, double ax, double ay, double bx, double by) {
        double dx=bx-ax, dy=by-ay;
        double largo=Math.hypot(dx,dy);
        if (largo < 17) return;
        double ux=dx/largo, uy=dy/largo;
        double mx=ax+dx*.55, my=ay+dy*.55;
        double atras=6.0, lado=3.3;
        g.setStroke(Color.web("#B1D9FF", .92));
        g.setLineWidth(1.5);
        g.strokeLine(mx, my, mx-ux*atras-uy*lado, my-uy*atras+ux*lado);
        g.strokeLine(mx, my, mx-ux*atras+uy*lado, my-uy*atras-ux*lado);
    }

    private void dibujarIndice(GraphicsContext g, ProyeccionXY p, Ciudad ciudad,
                               List<double[]> ocupados, boolean prioritario) {
        String texto = Integer.toString(ciudad.numeroVisible());
        double x = p.x(ciudad) + 7, y = p.y(ciudad) - 5;
        double anchoTexto = texto.length() * 6.2 + 3;
        double altoTexto = 13;
        double izq = x - 1, arr = y - 11;
        if (izq < 0 || arr < 0 || izq + anchoTexto > canvas.getWidth()
                || arr + altoTexto > canvas.getHeight()) return;
        if (!prioritario) {
            for (double[] otro : ocupados) {
                if (izq < otro[2] + 3 && izq + anchoTexto + 3 > otro[0]
                        && arr < otro[3] + 3 && arr + altoTexto + 3 > otro[1]) return;
            }
        }
        g.setFont(Font.font(10.5));
        g.setFill(Color.web(prioritario ? "#FFE09C" : "#E4F0FF"));
        g.fillText(texto, x, y);
        ocupados.add(new double[]{izq, arr, izq + anchoTexto, arr + altoTexto});
    }

    private void inspeccionar(double x,double y) {
        if(dataset==null) return;
        ProyeccionXY p=proyeccion();
        Ciudad cerca=null;
        double menor=13*13;
        for(Ciudad c:dataset.ciudades()) {
            double d=Math.pow(x-p.x(c),2)+Math.pow(y-p.y(c),2);
            if(d<menor) {menor=d;cerca=c;}
        }
        if(cerca!=null) {
            tooltip.setText(String.format(java.util.Locale.ROOT,"Ciudad %d  |  X: %.6f  Y: %.6f",
                    cerca.numeroVisible(),cerca.x(),cerca.y()));
            detalle.setText(tooltip.getText());
        } else {
            detalle.setText("Arrastra para desplazar · Rueda para zoom · Pasa sobre una ciudad");
            tooltip.setText("Consulta las coordenadas al pasar sobre una ciudad");
        }
    }
}
