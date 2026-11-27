package presentation;

import domain.Balon;
import domain.Cancha;
import domain.Jugador;
import domain.Partido;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;
import javax.swing.JPanel;

/**
 * Dibuja la pantalla de juego de la maqueta: barra de información arriba
 * (nombres, vida, barra de poder, marcador y tiempo) y la cancha con cielo,
 * pasto, arcos de red, personajes con aura, balón y efectos de los poderes.
 * Trabaja en "píxeles lógicos" de la resolución elegida y se escala a la ventana.
 */
public class PanelCancha extends JPanel {
    public static final int HUD_ALTO = 96;

    private static final Color CIELO = new Color(179, 255, 255);
    private static final Color PASTO = new Color(90, 158, 111);
    private static final Color HUD_FONDO = new Color(128, 128, 128);
    private static final Color VIDA = new Color(30, 230, 30);
    private static final Color PODER = new Color(0, 230, 240);

    private Partido partido;

    public PanelCancha() {
        setBackground(Color.BLACK);
        setDoubleBuffered(true);
    }

    public void setPartido(Partido partido) {
        this.partido = partido;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        if (partido == null) {
            return new Dimension(800, 500);
        }
        Cancha c = partido.getCancha();
        double f = 1.0;
        if (!GraphicsEnvironment.isHeadless()) {
            Rectangle b = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            f = Math.min(1.0, Math.min((b.width - 40.0) / c.getAncho(),
                    (b.height - 190.0) / (c.getAlto() + HUD_ALTO)));
        }
        return new Dimension((int) (c.getAncho() * f), (int) ((c.getAlto() + HUD_ALTO) * f));
    }

    // ------------------------------------------------------------ colores por personaje
    private static Color colorCabeza(String pais) {
        switch (pais) {
            case "Corea del Sur": return new Color(245, 245, 245);
            case "Camerún": return new Color(46, 94, 58);
            case "Nigeria": return new Color(30, 160, 70);
            case "Estados Unidos": return new Color(40, 70, 160);
            default: return new Color(150, 150, 150);
        }
    }

    private static Color colorBorde(String pais) {
        switch (pais) {
            case "Corea del Sur": return new Color(205, 40, 50);
            case "Camerún": return new Color(240, 200, 0);
            case "Nigeria": return Color.WHITE;
            case "Estados Unidos": return new Color(200, 40, 50);
            default: return Color.DARK_GRAY;
        }
    }

    private static Color colorAura(String pais) {
        switch (pais) {
            case "Corea del Sur": return new Color(30, 144, 255);
            case "Camerún": return new Color(255, 225, 0);
            case "Nigeria": return new Color(120, 200, 140);
            case "Estados Unidos": return new Color(170, 70, 220);
            default: return new Color(255, 255, 255);
        }
    }

    // ------------------------------------------------------------ pintura
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (partido == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Cancha c = partido.getCancha();
        double s = Math.min(getWidth() / (double) c.getAncho(), getHeight() / (double) (c.getAlto() + HUD_ALTO));
        g2.translate((getWidth() - c.getAncho() * s) / 2, (getHeight() - (c.getAlto() + HUD_ALTO) * s) / 2);
        g2.scale(s, s);

        dibujarInformacion(g2);
        g2.translate(0, HUD_ALTO);
        g2.setClip(0, 0, c.getAncho(), c.getAlto());
        dibujarCancha(g2);
        dibujarArcos(g2);
        dibujarJugadores(g2);
        dibujarBalones(g2);
        dibujarAvisos(g2);
        g2.dispose();
    }

    private void dibujarInformacion(Graphics2D g2) {
        Cancha c = partido.getCancha();
        int ancho = c.getAncho();
        g2.setColor(HUD_FONDO);
        g2.fillRect(0, 0, ancho, HUD_ALTO);
        g2.setColor(Color.DARK_GRAY);
        g2.drawRect(0, 0, ancho - 1, HUD_ALTO - 1);

        int anchoBarra = (int) (ancho * 0.38);
        dibujarBloqueJugador(g2, partido.getJugador1(), 12, anchoBarra, false);
        dibujarBloqueJugador(g2, partido.getJugador2(), ancho - 12 - anchoBarra, anchoBarra, true);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        centrar(g2, partido.getJugador1().getGoles() + " - " + partido.getJugador2().getGoles(), ancho / 2, 40);
        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 22));
        centrar(g2, textoTiempo(), ancho / 2, 68);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        if (partido.isMuerteSubita()) {
            g2.setColor(new Color(255, 90, 90));
            centrar(g2, "MUERTE SÚBITA", ancho / 2, 88);
        } else if (Partido.GOLES.equals(partido.getTipoPartido())) {
            g2.setColor(Color.WHITE);
            centrar(g2, "Gana quien llegue a " + partido.getLimite() + " goles", ancho / 2, 88);
        }
    }

    private String textoTiempo() {
        int segundos = Partido.TIEMPO.equals(partido.getTipoPartido())
                ? partido.getSegundosRestantes() : partido.getSegundosTranscurridos();
        if (partido.isMuerteSubita()) {
            segundos = 0;
        }
        return String.format("%02d : %02d", segundos / 60, segundos % 60);
    }

    private void dibujarBloqueJugador(Graphics2D g2, Jugador j, int x, int anchoBarra, boolean derecha) {
        String nombre = j.getPersonaje().getPais() + " (J" + j.getNumero() + ")";
        g2.setColor(Color.WHITE);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(nombre, derecha ? x + anchoBarra - fm.stringWidth(nombre) : x, 24);

        // vida
        double vida = j.getVidaActual();
        double max = j.getVidaMaxima();
        g2.setColor(new Color(60, 60, 60));
        g2.fillRect(x, 32, anchoBarra, 16);
        g2.setColor(vida / max > 0.25 ? VIDA : new Color(240, 60, 40));
        int w = (int) (anchoBarra * vida / max);
        g2.fillRect(derecha ? x + anchoBarra - w : x, 32, w, 16);
        g2.setColor(Color.BLACK);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        centrar(g2, Math.round(vida) + " / " + Math.round(max) + (j.isAturdido() ? "  ¡ATURDIDO!" : ""),
                x + anchoBarra / 2, 45);

        // barra de poder
        g2.setColor(new Color(60, 60, 60));
        g2.fillRect(x, 54, anchoBarra, 14);
        g2.setColor(PODER);
        int wp = (int) (anchoBarra * j.getBarraPoder() / Jugador.BARRA_MAXIMA);
        g2.fillRect(derecha ? x + anchoBarra - wp : x, 54, wp, 14);
        g2.setColor(Color.BLACK);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        String estadoPoder = j.isPoderActivo() ? "PODER ACTIVO: " + j.getPersonaje().getNombrePoder()
                : j.getBarraPoder() >= Jugador.BARRA_MAXIMA ? "¡PODER LISTO!" : "Poder";
        centrar(g2, estadoPoder, x + anchoBarra / 2, 65);

        // estadísticas y puntos
        g2.setColor(new Color(235, 235, 235));
        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        String stats = "Speed " + nivel(j, Jugador.SPEED) + "  Jump " + nivel(j, Jugador.JUMP)
                + "  Kick " + nivel(j, Jugador.KICK) + "  Survival " + nivel(j, Jugador.SURVIVAL)
                + "  |  Puntos " + j.getPuntos();
        fm = g2.getFontMetrics();
        g2.drawString(stats, derecha ? x + anchoBarra - fm.stringWidth(stats) : x, 86);
    }

    private int nivel(Jugador j, String estadistica) {
        try {
            return j.getNivel(estadistica);
        } catch (domain.DOPOSoccerException e) {
            return 0;
        }
    }

    private void centrar(Graphics2D g2, String texto, int cx, int y) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(texto, cx - fm.stringWidth(texto) / 2, y);
    }

    private void dibujarCancha(Graphics2D g2) {
        Cancha c = partido.getCancha();
        g2.setColor(CIELO);
        g2.fillRect(0, 0, c.getAncho(), c.getSuelo());
        g2.setColor(PASTO);
        g2.fillRect(0, c.getSuelo(), c.getAncho(), c.getAlto() - c.getSuelo());
        g2.setColor(new Color(20, 60, 30));
        g2.setStroke(new BasicStroke(3));
        g2.drawLine(0, c.getSuelo(), c.getAncho(), c.getSuelo());
        // marcas de la cancha (línea y círculo central)
        g2.setColor(new Color(255, 255, 255, 120));
        g2.setStroke(new BasicStroke(2));
        int r = (int) (60 * c.getEscala());
        g2.drawOval(c.getAncho() / 2 - r, c.getSuelo() - r, 2 * r, 2 * r);
        g2.drawLine(c.getAncho() / 2, c.getSuelo() - r, c.getAncho() / 2, c.getSuelo());
    }

    private void dibujarArcos(Graphics2D g2) {
        Cancha c = partido.getCancha();
        dibujarArco(g2, 0, c);
        dibujarArco(g2, c.getAncho() - c.getAnchoArco(), c);
    }

    private void dibujarArco(Graphics2D g2, int x, Cancha c) {
        int y = c.getYTravesano();
        int w = c.getAnchoArco();
        int h = c.getAltoArco();
        g2.setColor(new Color(255, 255, 255, 110));
        g2.fillRect(x, y, w, h);
        g2.setColor(new Color(255, 255, 255, 220));
        g2.setStroke(new BasicStroke(1));
        for (int i = 0; i <= w; i += 10) {
            g2.drawLine(x + i, y, x + i, y + h);
        }
        for (int j = 0; j <= h; j += 10) {
            g2.drawLine(x, y + j, x + w, y + j);
        }
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(c.getGrosorTravesano()));
        g2.drawLine(x, y + c.getGrosorTravesano() / 2, x + w, y + c.getGrosorTravesano() / 2);
        g2.setStroke(new BasicStroke(1));
    }

    // ------------------------------------------------------------ jugadores
    private void dibujarJugadores(Graphics2D g2) {
        dibujarJugador(g2, partido.getJugador1());
        dibujarJugador(g2, partido.getJugador2());
    }

    private void dibujarJugador(Graphics2D g2, Jugador j) {
        double e = partido.getCancha().getEscala();
        String pais = j.getPersonaje().getPais();
        double cx = j.getCabezaX();
        double cy = j.getCabezaY();
        double r = j.getRadioCabeza();
        int dir = j.getMiraA();
        long ms = System.currentTimeMillis();

        // aura del poder activo
        if (j.isPoderActivo()) {
            Color a = colorAura(pais);
            float pulso = (float) (1.0 + 0.12 * Math.sin(ms / 110.0));
            float radio = (float) (r * 2.3 * pulso);
            g2.setPaint(new RadialGradientPaint((float) cx, (float) cy, radio, new float[] {0f, 0.55f, 1f},
                    new Color[] {new Color(a.getRed(), a.getGreen(), a.getBlue(), 170),
                            new Color(a.getRed(), a.getGreen(), a.getBlue(), 120),
                            new Color(a.getRed(), a.getGreen(), a.getBlue(), 0)}));
            g2.fill(new Ellipse2D.Double(cx - radio, cy - radio, 2 * radio, 2 * radio));
        }

        // pies (con animación de patada)
        double[] pies = j.getZonaPies();
        g2.setColor(new Color(25, 25, 25));
        g2.fill(new RoundRectangle2D.Double(pies[0], pies[1], pies[2] - pies[0], pies[3] - pies[1] + 2 * e,
                10 * e, 10 * e));
        if (j.getTicksPatada() > 0) {
            double extension = Jugador.ALCANCE_PIE * e * Math.sin(Math.PI * (1 - j.getTicksPatada() / 12.0));
            double fx = dir > 0 ? pies[2] - 8 * e : pies[0] + 8 * e - extension;
            g2.fill(new RoundRectangle2D.Double(dir > 0 ? fx : fx, pies[1] - 8 * e, extension + 10 * e, 18 * e,
                    10 * e, 10 * e));
        }

        // cabeza
        g2.setColor(colorCabeza(pais));
        g2.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g2.setStroke(new BasicStroke((float) (4 * e)));
        g2.setColor(colorBorde(pais));
        g2.draw(new Ellipse2D.Double(cx - r + 2 * e, cy - r + 2 * e, 2 * r - 4 * e, 2 * r - 4 * e));
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(Color.BLACK);
        g2.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        // ojos hacia donde mira
        for (int i = 0; i < 2; i++) {
            double ex = cx + dir * (8 + i * 15) * e;
            double ey = cy - 8 * e;
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(ex - 6 * e, ey - 9 * e, 12 * e, 18 * e));
            g2.setColor(Color.BLACK);
            g2.draw(new Ellipse2D.Double(ex - 6 * e, ey - 9 * e, 12 * e, 18 * e));
            g2.fill(new Ellipse2D.Double(ex + dir * 1.5 * e - 2.5 * e, ey - 2.5 * e, 5 * e, 5 * e));
        }
        // boca
        g2.drawLine((int) (cx + dir * 4 * e), (int) (cy + 16 * e), (int) (cx + dir * 22 * e), (int) (cy + 16 * e));

        // etiqueta J1 / J2
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, (int) (14 * Math.max(e, 0.9))));
        g2.setColor(j.getNumero() == 1 ? new Color(20, 40, 220) : new Color(200, 20, 20));
        centrar(g2, "J" + j.getNumero(), (int) cx, (int) (cy - r - 8 * e));

        dibujarEfectoSobreJugador(g2, j, cx, cy, r, ms);
    }

    private void dibujarEfectoSobreJugador(Graphics2D g2, Jugador j, double cx, double cy, double r, long ms) {
        String efecto = j.getEfecto();
        double e = partido.getCancha().getEscala();
        g2.setStroke(new BasicStroke(3f));
        if (j.isAturdido() || Jugador.EFECTO_INCONSCIENTE.equals(efecto)) {
            // estrellas girando sobre la cabeza
            g2.setColor(new Color(255, 215, 0));
            for (int i = 0; i < 3; i++) {
                double ang = ms / 200.0 + i * 2 * Math.PI / 3;
                double sx = cx + Math.cos(ang) * r * 0.9;
                double sy = cy - r - 10 * e + Math.sin(ang) * 8 * e;
                g2.fill(new Ellipse2D.Double(sx - 5 * e, sy - 5 * e, 10 * e, 10 * e));
            }
        }
        if (Jugador.EFECTO_ELECTROCUTADO.equals(efecto)) {
            Random rnd = new Random(ms / 70);
            g2.setColor(new Color(255, 235, 0));
            for (int k = 0; k < 4; k++) {
                double ang = k * Math.PI / 2 + rnd.nextDouble();
                Path2D.Double rayo = new Path2D.Double();
                double px = cx + Math.cos(ang) * r;
                double py = cy + Math.sin(ang) * r;
                rayo.moveTo(px, py);
                for (int i = 1; i <= 3; i++) {
                    rayo.lineTo(px + Math.cos(ang) * i * 12 * e + (rnd.nextDouble() - 0.5) * 14 * e,
                            py + Math.sin(ang) * i * 12 * e + (rnd.nextDouble() - 0.5) * 14 * e);
                }
                g2.draw(rayo);
            }
        }
        if (Jugador.EFECTO_CONFUSION.equals(efecto)) {
            g2.setColor(Color.BLACK);
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, (int) (34 * Math.max(e, 0.9))));
            centrar(g2, "?", (int) (cx + r * 0.7), (int) (cy - r - 4 * e));
        }
        if (Jugador.EFECTO_EMPUJE.equals(efecto)) {
            g2.setColor(new Color(30, 144, 255));
            int sentido = -j.getDireccionAtaque();
            for (int i = 0; i < 3; i++) {
                double ax = cx - sentido * (r + 14 * e + i * 14 * e);
                double ay = cy + r * 0.2;
                g2.drawLine((int) ax, (int) (ay - 10 * e), (int) (ax + sentido * 10 * e), (int) ay);
                g2.drawLine((int) ax, (int) (ay + 10 * e), (int) (ax + sentido * 10 * e), (int) ay);
            }
        }
        g2.setStroke(new BasicStroke(1f));
    }

    // ------------------------------------------------------------ balones
    private void dibujarBalones(Graphics2D g2) {
        Balon real = partido.getBalon();
        for (Balon f : partido.getBalonesFalsos()) {
            dibujarBalon(g2, f); // idénticos al real: el rival no sabe cuál es cuál
        }
        dibujarEstelaDePoder(g2, real);
        dibujarBalon(g2, real);
    }

    private void dibujarBalon(Graphics2D g2, Balon b) {
        double r = b.getRadio();
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(b.getX() - r, b.getY() - r, 2 * r, 2 * r));
        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(2f));
        g2.draw(new Ellipse2D.Double(b.getX() - r, b.getY() - r, 2 * r, 2 * r));
        double r2 = r * 0.5;
        g2.fill(new Ellipse2D.Double(b.getX() - r2, b.getY() - r2, 2 * r2, 2 * r2));
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(b.getX() - r2 * 0.6, b.getY() - r2 * 0.7, r2 * 0.5, r2 * 0.5));
    }

    /** Efectos visuales del tiro de poder en vuelo (rayo, haz azul, tornado, brillo). */
    private void dibujarEstelaDePoder(Graphics2D g2, Balon b) {
        if (!b.isTiroPoder() || b.getDueno() == null) {
            return;
        }
        double e = partido.getCancha().getEscala();
        String pais = b.getDueno().getPersonaje().getPais();
        int dir = b.getDueno().getDireccionAtaque();
        double x = b.getX();
        double y = b.getY();
        double r = b.getRadio();
        long ms = System.currentTimeMillis();
        switch (pais) {
            case "Corea del Sur": {
                g2.setColor(new Color(30, 144, 255, 210));
                double largo = 150 * e;
                g2.fill(new RoundRectangle2D.Double(dir > 0 ? x - largo : x, y - r * 0.9, largo, r * 1.8, r, r));
                g2.setColor(Color.BLACK);
                g2.setStroke(new BasicStroke(2f));
                g2.drawLine((int) (x + dir * r * 1.5), (int) y, (int) (x + dir * r * 4), (int) y);
                g2.drawLine((int) (x + dir * r * 4), (int) y, (int) (x + dir * r * 3), (int) (y - r * 0.7));
                g2.drawLine((int) (x + dir * r * 4), (int) y, (int) (x + dir * r * 3), (int) (y + r * 0.7));
                break;
            }
            case "Camerún": {
                Random rnd = new Random(ms / 60);
                Path2D.Double rayo = new Path2D.Double();
                rayo.moveTo(x, y);
                for (int i = 1; i <= 8; i++) {
                    rayo.lineTo(x - dir * i * 20 * e, y + (i % 2 == 0 ? -1 : 1) * (10 + rnd.nextInt(14)) * e);
                }
                g2.setColor(new Color(255, 235, 0));
                g2.setStroke(new BasicStroke(4f));
                g2.draw(rayo);
                break;
            }
            case "Nigeria": {
                g2.setColor(new Color(120, 120, 150));
                g2.setStroke(new BasicStroke(2f));
                for (int i = 0; i < 6; i++) {
                    double w = (26 + i * 9) * e;
                    double yy = y + r - i * 9 * e;
                    g2.draw(new Ellipse2D.Double(x - w / 2 + Math.sin(ms / 80.0 + i) * 4 * e, yy - 5 * e, w, 10 * e));
                }
                break;
            }
            case "Estados Unidos":
                // Ilusión: los 8 balones deben verse exactamente iguales, así que el real no lleva brillo.
                break;
            default: {
                Color a = colorAura(pais);
                g2.setColor(new Color(a.getRed(), a.getGreen(), a.getBlue(), 120));
                g2.fill(new Ellipse2D.Double(x - r * 1.8, y - r * 1.8, r * 3.6, r * 3.6));
                break;
            }
        }
        g2.setStroke(new BasicStroke(1f));
    }

    private void dibujarAvisos(Graphics2D g2) {
        if (partido.getTicksGol() > 0 && partido.getUltimoGoleador() != null) {
            Cancha c = partido.getCancha();
            float alfa = Math.min(1f, partido.getTicksGol() / 30f);
            g2.setColor(new Color(0f, 0f, 0f, alfa));
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 64));
            centrar(g2, "¡GOL!", c.getAncho() / 2, c.getAlto() / 3);
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
            centrar(g2, partido.getUltimoGoleador().getPersonaje().getPais(), c.getAncho() / 2,
                    c.getAlto() / 3 + 34);
        }
    }
}
