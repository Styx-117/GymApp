package com.smartfit.gymApp.views;

import com.smartfit.gymApp.structures.arboles.NodoVisual;
import com.smartfit.gymApp.utils.UI;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Point2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/** Dibuja la estructura real y encuadra únicamente el espacio ocupado por sus nodos. */
public class PanelArbol extends JPanel implements Scrollable {
    private static final int ALTO = 28, PASO_Y = 62, MARGEN = 24;
    private static final int SEPARACION = 26, DESVIO = 30;
    private static final Font FUENTE = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font DETALLE = new Font("Segoe UI", Font.PLAIN, 10);
    private final List<Posicion> posiciones = new ArrayList<>();
    private final List<Enlace> enlaces = new ArrayList<>();
    private double anchoNodo = 76, anchoArbol, altoArbol, escala = 1;
    private boolean ajusteAutomatico = true;
    private long versionVista;
    private String resaltado;

    private record Rama(NodoVisual nodo, Rama izquierda, Rama derecha,
                        double ancho, double centro, double inicioDerecho, int niveles) {}
    private record Pendiente(Rama rama, double x, int nivel) {}
    private record Posicion(NodoVisual nodo, double x, double y) {}
    private record Enlace(double x1, double y1, double x2, double y2) {}

    public PanelArbol() {
        setBackground(UI.PANEL);
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                if (ajusteAutomatico) actualizarVista();
            }
        });
    }

    public void setRaiz(NodoVisual raiz) {
        posiciones.clear();
        enlaces.clear();
        anchoArbol = altoArbol = 0;
        resaltado = null;
        if (raiz != null) distribuir(raiz);
        ajustarVista();
    }

    private void distribuir(NodoVisual raiz) {
        List<NodoVisual> orden = new ArrayList<>();
        ArrayDeque<NodoVisual> pila = new ArrayDeque<>();
        pila.push(raiz);
        anchoNodo = 76;
        boolean soloIzquierda = true, soloDerecha = true;
        FontMetrics texto = getFontMetrics(FUENTE), detalle = getFontMetrics(DETALLE);
        while (!pila.isEmpty()) {
            NodoVisual n = pila.pop();
            orden.add(n);
            anchoNodo = Math.max(anchoNodo,
                    Math.max(texto.stringWidth(n.etiqueta()), detalle.stringWidth(n.detalle())) + 20);
            soloIzquierda &= n.derecho() == null;
            soloDerecha &= n.izquierdo() == null;
            if (n.izquierdo() != null) pila.push(n.izquierdo());
            if (n.derecho() != null) pila.push(n.derecho());
        }

        // Los códigos consecutivos forman una cadena: usa el ancho disponible sin alterar sus enlaces.
        if (orden.size() >= 5 && (soloIzquierda || soloDerecha)) {
            distribuirCadena(orden, soloDerecha);
            return;
        }

        // Límites de abajo hacia arriba, sin reservar niveles vacíos ni usar recursión.
        IdentityHashMap<NodoVisual, Rama> ramas = new IdentityHashMap<>();
        for (int i = orden.size() - 1; i >= 0; i--) {
            NodoVisual n = orden.get(i);
            Rama izquierda = ramas.get(n.izquierdo()), derecha = ramas.get(n.derecho());
            double ancho = anchoNodo, centro = anchoNodo / 2, inicioDerecho = 0;
            if (izquierda != null && derecha != null) {
                inicioDerecho = izquierda.ancho + SEPARACION;
                centro = (izquierda.centro + inicioDerecho + derecha.centro) / 2;
                ancho = inicioDerecho + derecha.ancho;
            } else if (izquierda != null) {
                centro = izquierda.centro + DESVIO;
                ancho = Math.max(izquierda.ancho, centro + anchoNodo / 2);
            } else if (derecha != null) {
                centro = Math.max(anchoNodo / 2, derecha.centro - DESVIO);
                inicioDerecho = centro + DESVIO - derecha.centro;
                ancho = Math.max(centro + anchoNodo / 2, inicioDerecho + derecha.ancho);
            }
            int niveles = 1 + Math.max(izquierda == null ? 0 : izquierda.niveles,
                    derecha == null ? 0 : derecha.niveles);
            ramas.put(n, new Rama(n, izquierda, derecha, ancho, centro, inicioDerecho, niveles));
        }

        Rama base = ramas.get(raiz);
        anchoArbol = base.ancho;
        altoArbol = (base.niveles - 1) * (double) PASO_Y + ALTO + 18;
        ArrayDeque<Pendiente> pendientes = new ArrayDeque<>();
        pendientes.add(new Pendiente(base, 0, 0));
        while (!pendientes.isEmpty()) {
            Pendiente p = pendientes.remove();
            Rama r = p.rama;
            double x = p.x + r.centro, y = p.nivel * (double) PASO_Y;
            posiciones.add(new Posicion(r.nodo, x, y));
            if (r.izquierda != null) {
                enlaces.add(new Enlace(x, y + ALTO, p.x + r.izquierda.centro, y + PASO_Y));
                pendientes.add(new Pendiente(r.izquierda, p.x, p.nivel + 1));
            }
            if (r.derecha != null) {
                double inicio = p.x + r.inicioDerecho;
                enlaces.add(new Enlace(x, y + ALTO, inicio + r.derecha.centro, y + PASO_Y));
                pendientes.add(new Pendiente(r.derecha, inicio, p.nivel + 1));
            }
        }
    }

    private void distribuirCadena(List<NodoVisual> nodos, boolean derecha) {
        double pasoX = anchoNodo + SEPARACION;
        int pasoY = 18;
        anchoArbol = anchoNodo + (nodos.size() - 1) * pasoX;
        altoArbol = (nodos.size() - 1) * (double) pasoY + ALTO + 18;
        for (int i = 0; i < nodos.size(); i++) {
            double x = anchoNodo / 2 + (derecha ? i : nodos.size() - 1 - i) * pasoX;
            double y = i * (double) pasoY;
            if (i > 0) {
                Posicion anterior = posiciones.get(i - 1);
                enlaces.add(new Enlace(anterior.x, anterior.y + ALTO / 2.0, x, y + ALTO / 2.0));
            }
            posiciones.add(new Posicion(nodos.get(i), x, y));
        }
    }

    public JPanel crearControlesVista() {
        JPanel controles = UI.fila();
        JButton menos = UI.boton("−"), mas = UI.boton("+"), real = UI.boton("100%"), todo = UI.boton("Ver todo");
        JLabel porcentaje = UI.etiqueta(estadoEscala());
        menos.setToolTipText("Alejar el árbol");
        mas.setToolTipText("Acercar el árbol");
        real.setToolTipText("Mostrar las etiquetas a tamaño normal");
        todo.setToolTipText("Ajustar todo el árbol al espacio disponible");
        menos.addActionListener(e -> cambiarEscala(escala / 1.25));
        mas.addActionListener(e -> cambiarEscala(escala * 1.25));
        real.addActionListener(e -> cambiarEscala(1));
        todo.addActionListener(e -> ajustarVista());
        for (JComponent c : new JComponent[]{menos, mas, real, todo, porcentaje}) controles.add(c);
        addPropertyChangeListener("vista", e -> porcentaje.setText(estadoEscala()));
        return controles;
    }

    private String estadoEscala() {
        return (ajusteAutomatico ? "Ajustado · " : "") + Math.round(escala * 100) + "%";
    }

    public void ajustarVista() {
        long version = ++versionVista;
        ajusteAutomatico = true;
        actualizarVista();
        SwingUtilities.invokeLater(() -> {
            if (ajusteAutomatico && version == versionVista) {
                actualizarVista();
                if (getParent() instanceof JViewport ventana) ventana.setViewPosition(new Point());
            }
        });
    }

    public void cambiarEscala(double nuevaEscala) {
        if (!Double.isFinite(nuevaEscala) || nuevaEscala <= 0) return;
        long version = ++versionVista;
        Rectangle visible = getVisibleRect();
        Point2D centro = new Point2D.Double((visible.getCenterX() - origenX()) / escala,
                (visible.getCenterY() - MARGEN) / escala);
        ajusteAutomatico = false;
        escala = Math.max(0.05, Math.min(3, nuevaEscala));
        actualizarVista();
        SwingUtilities.invokeLater(() -> { if (!ajusteAutomatico && version == versionVista) centrar(centro); });
    }

    private void actualizarVista() {
        if (ajusteAutomatico) {
            Dimension espacio = getParent() instanceof JViewport ventana ? ventana.getExtentSize() : getSize();
            escala = posiciones.isEmpty() || espacio.width <= 2 * MARGEN || espacio.height <= 2 * MARGEN
                    ? 1 : Math.min(1, Math.min((espacio.width - 2 * MARGEN) / anchoArbol,
                                              (espacio.height - 2 * MARGEN) / altoArbol));
        }
        revalidate();
        repaint();
        firePropertyChange("vista", null, escala);
    }

    public void setResaltado(String etiqueta) {
        versionVista++;
        resaltado = etiqueta;
        repaint();
        for (Posicion p : posiciones) {
            if (p.nodo.etiqueta().equals(etiqueta)) {
                if (escala < 0.75) cambiarEscala(1);
                long version = versionVista;
                SwingUtilities.invokeLater(() -> {
                    if (version == versionVista) centrar(new Point2D.Double(p.x, p.y + ALTO / 2.0));
                });
                break;
            }
        }
    }

    private void centrar(Point2D punto) {
        if (getParent() instanceof JViewport ventana) {
            // El zoom puede haber cambiado el tamaño antes de procesarse el layout de Swing.
            if (ventana.getParent() instanceof JScrollPane scroll) scroll.doLayout();
            ventana.doLayout();
            Dimension espacio = ventana.getExtentSize();
            int x = (int) Math.round(origenX() + punto.getX() * escala - espacio.width / 2.0);
            int y = (int) Math.round(MARGEN + punto.getY() * escala - espacio.height / 2.0);
            ventana.setViewPosition(new Point(Math.max(0, Math.min(x, getWidth() - espacio.width)),
                    Math.max(0, Math.min(y, getHeight() - espacio.height))));
        }
    }

    private double origenX() {
        return Math.max(MARGEN, (getWidth() - anchoArbol * escala) / 2);
    }

    @Override public Dimension getPreferredSize() {
        return new Dimension((int) Math.ceil(anchoArbol * escala) + 2 * MARGEN,
                (int) Math.ceil(altoArbol * escala) + 2 * MARGEN);
    }

    @Override protected void paintComponent(Graphics original) {
        super.paintComponent(original);
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (posiciones.isEmpty()) {
                g.setColor(Color.GRAY);
                g.setFont(new Font("Segoe UI", Font.ITALIC, 15));
                g.drawString("Árbol vacío", MARGEN, 30);
                return;
            }
            g.translate(origenX(), MARGEN);
            g.scale(escala, escala);
            g.setColor(new Color(120, 120, 150));
            g.setStroke(new BasicStroke(2f));
            for (Enlace e : enlaces) g.draw(new java.awt.geom.Line2D.Double(e.x1, e.y1, e.x2, e.y2));
            for (Posicion p : posiciones) {
                g.setColor(p.nodo.etiqueta().equals(resaltado) ? new Color(80, 200, 120) : UI.ACENTO);
                g.fill(new java.awt.geom.RoundRectangle2D.Double(p.x - anchoNodo / 2, p.y, anchoNodo, ALTO, 14, 14));
                g.setColor(Color.BLACK);
                g.setFont(FUENTE);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(p.nodo.etiqueta(), (float) (p.x - fm.stringWidth(p.nodo.etiqueta()) / 2.0),
                        (float) (p.y + (ALTO - fm.getHeight()) / 2.0 + fm.getAscent()));
                String detalle = p.nodo.detalle();
                if (!detalle.isEmpty()) {
                    g.setColor(Color.LIGHT_GRAY);
                    g.setFont(DETALLE);
                    g.drawString(detalle, (float) (p.x - g.getFontMetrics().stringWidth(detalle) / 2.0),
                            (float) (p.y + ALTO + 12));
                }
            }
        } finally {
            g.dispose();
        }
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(700, 320); }
    @Override public int getScrollableUnitIncrement(Rectangle visible, int orientacion, int direccion) { return 24; }
    @Override public int getScrollableBlockIncrement(Rectangle visible, int orientacion, int direccion) {
        return Math.max(24, (orientacion == SwingConstants.HORIZONTAL ? visible.width : visible.height) - 24);
    }
    @Override public boolean getScrollableTracksViewportWidth() {
        return ajusteAutomatico || getParent() instanceof JViewport v && getPreferredSize().width <= v.getWidth();
    }
    @Override public boolean getScrollableTracksViewportHeight() {
        return ajusteAutomatico || getParent() instanceof JViewport v && getPreferredSize().height <= v.getHeight();
    }
}
