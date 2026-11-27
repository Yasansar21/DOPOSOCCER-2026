package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

/** Íconos circulares de los cuadros de diálogo de la maqueta (información y error). */
public class IconoMensaje implements Icon {
    public static final int INFORMACION = 0;
    public static final int ERROR = 1;

    private static final int TAMANO = 76;
    private final int tipo;

    public IconoMensaje(int tipo) {
        this.tipo = tipo;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(tipo == ERROR ? new Color(244, 81, 30) : new Color(0, 170, 255));
        g2.fillOval(x, y, TAMANO, TAMANO);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int cx = x + TAMANO / 2;
        int cy = y + TAMANO / 2;
        if (tipo == ERROR) {
            g2.drawLine(cx - 15, cy - 15, cx + 15, cy + 15);
            g2.drawLine(cx + 15, cy - 15, cx - 15, cy + 15);
        } else {
            g2.fillOval(cx - 5, y + 14, 11, 11);
            g2.drawLine(cx, cy - 6, cx, cy + 20);
        }
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return TAMANO;
    }

    @Override
    public int getIconHeight() {
        return TAMANO;
    }
}
