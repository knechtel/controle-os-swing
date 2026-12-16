package com.controleos.ui;

import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/** Equivalente ao screen.py: escala de fontes pela resolução e centralização de janelas. */
public final class ScreenUtil {

    /** Resolução de referência para a qual o layout foi desenhado. */
    private static final double BASE_WIDTH = 1366;
    private static final double BASE_HEIGHT = 768;

    private static double factor = 1.0;
    private static boolean scaled;

    private ScreenUtil() {}

    /** Quanto a tela atual é maior que a de referência (nunca menos que 1). */
    public static double screenFactor() {
        if (GraphicsEnvironment.isHeadless()) {
            return 1.0;
        }
        Dimension s = Toolkit.getDefaultToolkit().getScreenSize();
        return Math.max(1.0, Math.min(s.width / BASE_WIDTH, s.height / BASE_HEIGHT));
    }

    /** Aumenta as fontes padrão do Swing conforme a tela. Chamar antes de criar componentes. */
    public static double scaleUi() {
        if (scaled) {
            return factor;
        }
        scaled = true;
        factor = screenFactor();
        if (factor <= 1.0) {
            return factor;
        }
        List<Object> keys = new ArrayList<>(UIManager.getLookAndFeelDefaults().keySet());
        for (Object key : keys) {
            Object value = UIManager.get(key);
            if (value instanceof Font font) {
                float size = Math.round(font.getSize2D() * factor);
                UIManager.put(key, new FontUIResource(font.deriveFont(size)));
            }
        }
        return factor;
    }

    public static int scaled(int px) {
        return (int) Math.round(px * factor);
    }

    /** Centraliza a janela; sem tamanho usa o preferido, nunca maior que a tela. */
    public static void centerWindow(Window w, Integer width, Integer height) {
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        if (width == null || height == null) {
            w.pack();
        }
        int ww = Math.min(width != null ? width : w.getWidth(), screen.width);
        int hh = Math.min(height != null ? height : w.getHeight(), screen.height);
        w.setSize(ww, hh);
        w.setLocation(screen.x + Math.max(0, (screen.width - ww) / 2),
                      screen.y + Math.max(0, (screen.height - hh) / 2));
    }

    public static void centerWindow(Window w) {
        centerWindow(w, null, null);
    }
}
