package mx.unam.tsp.exportacion;

import mx.unam.tsp.modelo.Ciudad;
import mx.unam.tsp.modelo.Dataset;
import mx.unam.tsp.modelo.RegistroIteracion;
import mx.unam.tsp.modelo.ResultadoACO;
import mx.unam.tsp.visual.ProyeccionXY;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Locale;

/** Exportación PNG sin dependencias de JavaFX/SwingFXUtils; usa los datos reales del resultado. */
public final class ExportadorImagenes {
    private static final Color FONDO = new Color(9, 21, 37);
    private static final Color TARJETA = new Color(19, 36, 57);
    private static final Color REJILLA = new Color(44, 69, 91);
    private static final Color TEXTO = new Color(229, 241, 250);
    private static final Color SUAVE = new Color(150, 178, 200);
    private static final Color RUTA = new Color(245, 105, 121);
    private static final Color NODO = new Color(73, 179, 239);
    private static final Color INICIO = new Color(255, 186, 74);
    private static final Color CIAN = new Color(51, 205, 228);

    private ExportadorImagenes() { }

    public static void ruta(Path archivo, Dataset dataset, ResultadoACO resultado) throws IOException {
        if (resultado.mejorRuta() == null) throw new IllegalArgumentException("No existe ruta para exportar");
        int ancho = 1500, alto = 950;
        BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparar(imagen);
        try {
            g.setColor(FONDO);
            g.fillRect(0, 0, ancho, alto);
            g.setColor(TEXTO);
            g.setFont(new Font("SansSerif", Font.BOLD, 32));
            g.drawString("SISTEMA TSP  /  RECORRIDO OPTIMIZADO", 70, 68);
            g.setFont(new Font("SansSerif", Font.PLAIN, 19));
            g.setColor(SUAVE);
            g.drawString(dataset.nombre() + "  •  " + dataset.cantidad() + " ciudades  •  Ant System (ACO)", 70, 103);
            g.setColor(TARJETA);
            g.fillRoundRect(50, 134, ancho - 100, 680, 22, 22);
            g.setColor(REJILLA);
            g.setStroke(new BasicStroke(1f));
            for (int i = 1; i < 10; i++) {
                int gx = 70 + i * 135;
                g.drawLine(gx, 157, gx, 793);
            }
            for (int i = 1; i < 7; i++) {
                int gy = 157 + i * 90;
                g.drawLine(70, gy, 1430, gy);
            }
            ProyeccionXY proyeccion = new ProyeccionXY(dataset, 1390, 650, 65, 1, 0, 0);
            int[] tour = resultado.mejorRuta().indices();
            g.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(RUTA);
            for (int i = 0; i + 1 < tour.length; i++) {
                Ciudad a = dataset.ciudades().get(tour[i]);
                Ciudad b = dataset.ciudades().get(tour[i + 1]);
                g.drawLine((int)Math.round(55 + proyeccion.x(a)), (int)Math.round(145 + proyeccion.y(a)),
                        (int)Math.round(55 + proyeccion.x(b)), (int)Math.round(145 + proyeccion.y(b)));
            }
            for (Ciudad c : dataset.ciudades()) {
                int x = (int)Math.round(55 + proyeccion.x(c));
                int y = (int)Math.round(145 + proyeccion.y(c));
                boolean inicial = c.numeroVisible() == resultado.ciudadInicialVisible();
                g.setColor(inicial ? INICIO : NODO);
                g.fillOval(x - (inicial ? 8 : 5), y - (inicial ? 8 : 5), inicial ? 16 : 10, inicial ? 16 : 10);
                if (dataset.cantidad() <= 59 || inicial) {
                    g.setColor(TEXTO);
                    g.setFont(new Font("SansSerif", Font.PLAIN, 12));
                    g.drawString(Integer.toString(c.numeroVisible()), x + 8, y - 7);
                }
            }
            g.setColor(TEXTO);
            g.setFont(new Font("SansSerif", Font.BOLD, 26));
            g.drawString(String.format(Locale.ROOT, "Mejor distancia: %,.6f unidades XY", resultado.mejorRuta().distanciaTotal()), 70, 873);
            g.setFont(new Font("SansSerif", Font.PLAIN, 18));
            g.setColor(SUAVE);
            g.drawString("Origen: ciudad " + resultado.ciudadInicialVisible() + "   |   Semilla: "
                    + resultado.configuracion().semilla() + "   |   Estado: " + resultado.estado(), 70, 909);
        } finally { g.dispose(); }
        guardarNuevo(imagen, archivo);
    }

    public static void convergencia(Path archivo, ResultadoACO resultado) throws IOException {
        List<RegistroIteracion> registros = resultado.historial();
        if (registros.isEmpty()) throw new IllegalArgumentException("No hay iteraciones para graficar");
        int ancho = 1450, alto = 850;
        BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparar(imagen);
        try {
            g.setColor(FONDO);
            g.fillRect(0, 0, ancho, alto);
            g.setColor(TEXTO);
            g.setFont(new Font("SansSerif", Font.BOLD, 32));
            g.drawString("CONVERGENCIA  /  ANT COLONY OPTIMIZATION", 74, 77);
            g.setFont(new Font("SansSerif", Font.PLAIN, 19));
            g.setColor(SUAVE);
            g.drawString(resultado.dataset() + "  ·  mejor costo acumulado por iteración", 74, 111);
            g.setColor(TARJETA);
            g.fillRoundRect(60, 146, 1320, 608, 20, 20);
            int izq=180, der=1320, arriba=205, abajo=675;
            double minimo = registros.stream().mapToDouble(RegistroIteracion::mejorHistorico).min().orElse(0);
            double maximo = registros.stream().mapToDouble(RegistroIteracion::mejorHistorico).max().orElse(1);
            double rango = Math.max(1e-9, maximo-minimo);
            double top = maximo + 0.12*rango;
            double bot = Math.max(0, minimo - 0.12*rango);
            double intervalo = Math.max(1e-9, top-bot);
            g.setFont(new Font("SansSerif", Font.PLAIN, 16));
            for (int k=0; k<=5; k++) {
                int y = arriba + (abajo-arriba)*k/5;
                double valor = top - (top-bot)*k/5.0;
                g.setColor(REJILLA);
                g.drawLine(izq,y,der,y);
                g.setColor(SUAVE);
                g.drawString(String.format(Locale.ROOT,"%,.1f",valor), 76,y+5);
            }
            int maxIter = registros.get(registros.size()-1).iteracion();
            for (int k=0; k<=5; k++) {
                int x=izq + (der-izq)*k/5;
                g.setColor(REJILLA);
                g.drawLine(x,arriba,x,abajo);
                g.setColor(SUAVE);
                g.drawString(Integer.toString(maxIter*k/5),x-12,abajo+28);
            }
            g.setColor(CIAN);
            g.setStroke(new BasicStroke(3.2f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            int px=-1,py=-1;
            for (RegistroIteracion r : registros) {
                int x=izq + (int)Math.round((der-izq)*(r.iteracion()-1)/(double)Math.max(1,maxIter-1));
                int y=abajo - (int)Math.round((abajo-arriba)*(r.mejorHistorico()-bot)/intervalo);
                if (px>=0) g.drawLine(px,py,x,y);
                px=x;py=y;
            }
            g.setColor(TEXTO);
            g.setFont(new Font("SansSerif",Font.BOLD,18));
            g.drawString("ITERACIONES",680,750);
            g.drawString(String.format(Locale.ROOT,"Costo final: %,.6f unidades XY",registros.get(registros.size()-1).mejorHistorico()),76,802);
        } finally { g.dispose(); }
        guardarNuevo(imagen,archivo);
    }

    private static Graphics2D preparar(BufferedImage imagen) {
        Graphics2D g = imagen.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }

    private static void guardarNuevo(BufferedImage imagen, Path archivo) throws IOException {
        Path absoluto = archivo.toAbsolutePath();
        if (absoluto.getParent()!=null) Files.createDirectories(absoluto.getParent());
        try (var salida=Files.newOutputStream(absoluto, StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE)) {
            if (!ImageIO.write(imagen,"png",salida)) throw new IOException("No hay codificador PNG disponible");
        }
    }
}
