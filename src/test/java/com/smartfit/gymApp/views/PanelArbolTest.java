package com.smartfit.gymApp.views;

import com.smartfit.gymApp.structures.arboles.ABB;
import com.smartfit.gymApp.structures.arboles.ArbolBinario;
import com.smartfit.gymApp.structures.arboles.NodoVisual;
import com.smartfit.gymApp.structures.arboles.Recorridos;
import com.smartfit.gymApp.structures.avl.ArbolAVL;
import com.smartfit.gymApp.utils.UI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;

import static org.junit.jupiter.api.Assertions.*;

class PanelArbolTest {
    private PanelArbol panel;
    private JScrollPane scroll;

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void encuadraTodosLosNodosDeUnAbbInclinadoSinEspacioExcesivo(boolean inverso) throws Exception {
        ABB<Integer> arbol = equipos(15, inverso);
        String estructura = arbol.preorden();
        montar(arbol.getRaizVisual(), 1100, 300);
        enEdt(() -> {
            comprobarAjuste();
            BufferedImage imagen = imagenVisible();
            assertEquals(15, nodosVisibles(imagen));
            Rectangle nodos = limites(imagen, UI.ACENTO);
            assertTrue(Math.abs(nodos.getCenterX() - imagen.getWidth() / 2.0) < 2,
                    "El conjunto de nodos debe estar centrado, incluso en un árbol inclinado");
            panel.cambiarEscala(1);
            assertTrue(panel.getPreferredSize().width < 2000,
                    "Una cadena de 15 nodos no debe reservar miles de píxeles vacíos");
            assertEquals(estructura, arbol.preorden(), "El dibujo debe conservar la estructura del ABB");
        });
        estabilizar();
    }

    @Test
    void buscarAcercaElResultadoYActualizarRecuperaElEncuadre() throws Exception {
        ABB<Integer> arbol = equipos(15, false);
        montar(arbol.getRaizVisual(), 900, 300);
        enEdt(() -> panel.setResaltado("EQ-0015"));
        estabilizar();
        enEdt(() -> {
            Rectangle encontrado = limites(imagenVisible(), new Color(80, 200, 120));
            assertTrue(encontrado.width >= 70, "La búsqueda debe acercar la etiqueta para leerla");
            assertTrue(encontrado.height >= 26, "El nodo encontrado debe quedar completamente visible");
            assertNotEquals(new Point(), scroll.getViewport().getViewPosition());
            arbol.insertar(16);
            panel.setRaiz(arbol.getRaizVisual());
        });
        estabilizar();
        enEdt(() -> {
            comprobarAjuste();
            assertEquals(new Point(), scroll.getViewport().getViewPosition());
            assertEquals(16, nodosVisibles(imagenVisible()), "El registro nuevo debe quedar dentro del encuadre");
            scroll.setSize(500, 220);
        });
        estabilizar();
        enEdt(() -> {
            comprobarAjuste();
            assertEquals(16, nodosVisibles(imagenVisible()));
        });
    }

    @Test
    void encuadraAvlYBinarioSinModificarSusRecorridos() throws Exception {
        ArbolAVL<Integer> avl = new ArbolAVL<>();
        ArbolBinario<Integer> binario = new ArbolBinario<>();
        for (int i = 1; i <= 31; i++) { avl.insertar(i); binario.insertar(i); }
        for (NodoVisual raiz : new NodoVisual[]{avl.getRaizVisual(), binario.getRaizVisual()}) {
            String recorrido = Recorridos.preorden(raiz);
            montar(raiz, 700, 320);
            enEdt(() -> {
                comprobarAjuste();
                Rectangle nodos = limites(imagenVisible(), UI.ACENTO);
                assertTrue(nodos.width > 0 && nodos.height > 0);
                assertTrue(nodos.x >= 20 && nodos.y >= 20);
                assertTrue(nodos.getMaxX() < scroll.getViewport().getWidth() - 20);
                assertTrue(nodos.getMaxY() < scroll.getViewport().getHeight() - 20);
                assertEquals(recorrido, Recorridos.preorden(raiz));
            });
        }
    }

    @Test
    void controlesPermitenAmpliarYVolverAVerTodoInclusoAlVaciarElArbol() throws Exception {
        montar(equipos(20, false).getRaizVisual(), 900, 300);
        JPanel[] controles = new JPanel[1];
        enEdt(() -> {
            controles[0] = panel.crearControlesVista();
            boton(controles[0], "100%").doClick();
        });
        estabilizar();
        enEdt(() -> {
            assertTrue(scroll.getVerticalScrollBar().isVisible());
            boton(controles[0], "Ver todo").doClick();
        });
        estabilizar();
        enEdt(() -> {
            comprobarAjuste();
            assertEquals(20, nodosVisibles(imagenVisible()));
            panel.setRaiz(null);
        });
        estabilizar();
        enEdt(() -> {
            comprobarAjuste();
            assertTrue(limites(imagenVisible(), UI.ACENTO).isEmpty());
        });
    }

    private ABB<Integer> equipos(int cantidad, boolean inverso) {
        ABB<Integer> arbol = new ABB<>();
        arbol.setEtiquetador(i -> String.format("EQ-%04d", i));
        for (int i = 1; i <= cantidad; i++) arbol.insertar(inverso ? cantidad + 1 - i : i);
        return arbol;
    }

    private void montar(NodoVisual raiz, int ancho, int alto) throws Exception {
        enEdt(() -> {
            panel = new PanelArbol();
            scroll = new JScrollPane(panel);
            scroll.setSize(ancho, alto);
            scroll.doLayout();
            scroll.getViewport().doLayout();
            panel.setRaiz(raiz);
        });
        estabilizar();
    }

    private void estabilizar() throws Exception {
        // Los componentes no se muestran en una ventana: se procesa también su layout diferido.
        for (int i = 0; i < 4; i++) enEdt(() -> {
            scroll.doLayout();
            scroll.getViewport().doLayout();
        });
    }

    private void comprobarAjuste() {
        assertFalse(scroll.getHorizontalScrollBar().isVisible());
        assertFalse(scroll.getVerticalScrollBar().isVisible());
        Dimension disponible = scroll.getViewport().getExtentSize();
        assertTrue(panel.getPreferredSize().width <= disponible.width + 1);
        assertTrue(panel.getPreferredSize().height <= disponible.height + 1);
    }

    private BufferedImage imagenVisible() {
        JViewport ventana = scroll.getViewport();
        BufferedImage imagen = new BufferedImage(ventana.getWidth(), ventana.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagen.createGraphics();
        ventana.paint(g);
        g.dispose();
        return imagen;
    }

    private static Rectangle limites(BufferedImage imagen, Color color) {
        Rectangle limites = null;
        for (int y = 0; y < imagen.getHeight(); y++) for (int x = 0; x < imagen.getWidth(); x++) {
            if (imagen.getRGB(x, y) == color.getRGB()) {
                if (limites == null) limites = new Rectangle(x, y, 1, 1);
                else limites.add(new Rectangle(x, y, 1, 1));
            }
        }
        return limites == null ? new Rectangle() : limites;
    }

    private static int nodosVisibles(BufferedImage imagen) {
        int ancho = imagen.getWidth(), alto = imagen.getHeight(), nodos = 0;
        boolean[] visto = new boolean[ancho * alto];
        ArrayDeque<Integer> pendientes = new ArrayDeque<>();
        for (int y = 0; y < alto; y++) for (int x = 0; x < ancho; x++) {
            int inicio = y * ancho + x;
            if (visto[inicio] || imagen.getRGB(x, y) != UI.ACENTO.getRGB()) continue;
            pendientes.add(inicio);
            visto[inicio] = true;
            int area = 0;
            while (!pendientes.isEmpty()) {
                int pixel = pendientes.remove(), px = pixel % ancho, py = pixel / ancho;
                area++;
                for (int[] paso : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                    int nx = px + paso[0], ny = py + paso[1];
                    if (nx < 0 || ny < 0 || nx >= ancho || ny >= alto) continue;
                    int siguiente = ny * ancho + nx;
                    if (!visto[siguiente] && imagen.getRGB(nx, ny) == UI.ACENTO.getRGB()) {
                        visto[siguiente] = true;
                        pendientes.add(siguiente);
                    }
                }
            }
            // Ignora los diminutos huecos amarillos del interior de las letras.
            if (area > 25) nodos++;
        }
        return nodos;
    }

    private static JButton boton(JPanel controles, String texto) {
        for (Component c : controles.getComponents()) if (c instanceof JButton b && b.getText().equals(texto)) return b;
        throw new AssertionError("Botón no encontrado: " + texto);
    }

    private static void enEdt(Runnable accion) throws Exception { SwingUtilities.invokeAndWait(accion); }
}
