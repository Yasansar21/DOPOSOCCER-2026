package presentation;

import domain.DOPOSoccer;
import domain.DOPOSoccerException;
import domain.Jugador;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.Window;
import java.util.HashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** "Mejora estadísticas - Jugador N (País)": puntos disponibles, nivel 1 a 10 y botón + por estadística. */
public class DialogoMejoras extends JDialog {
    private final DOPOSoccer juego;
    private final DOPOSoccerGUI gui;
    private int numero = 1;

    private JLabel lblEncabezado;
    private JLabel lblPuntos;
    private JLabel lblCosto;
    private JComboBox<String> cbJugador;
    private final Map<String, PanelNivel> niveles = new HashMap<>();
    private final Map<String, JButton> botones = new HashMap<>();

    public DialogoMejoras(Window dueno, DOPOSoccer juego, DOPOSoccerGUI gui) {
        super(dueno, ModalityType.APPLICATION_MODAL);
        this.juego = juego;
        this.gui = gui;
        prepararElementos();
        prepararAcciones();
        refrescar();
        pack();
        setLocationRelativeTo(dueno);
    }

    private void prepararElementos() {
        setUndecorated(true);
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBorder(BorderFactory.createLineBorder(Color.BLACK));

        lblEncabezado = new JLabel();
        lblEncabezado.setOpaque(true);
        lblEncabezado.setBackground(new Color(135, 206, 250));
        lblEncabezado.setFont(lblEncabezado.getFont().deriveFont(Font.PLAIN, 18f));
        lblEncabezado.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        raiz.add(lblEncabezado, BorderLayout.NORTH);

        JPanel cuerpo = new JPanel(new GridBagLayout());
        cuerpo.setBorder(BorderFactory.createEmptyBorder(14, 22, 8, 22));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.WEST;

        lblPuntos = new JLabel();
        lblPuntos.setFont(lblPuntos.getFont().deriveFont(Font.BOLD, 16f));
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        cuerpo.add(lblPuntos, c);

        cbJugador = new JComboBox<>(new String[] {"Jugador 1", "Jugador 2"});
        c.gridx = 2;
        c.gridwidth = 1;
        c.anchor = GridBagConstraints.EAST;
        cuerpo.add(cbJugador, c);

        c.anchor = GridBagConstraints.WEST;
        c.gridy = 1;
        c.gridx = 0;
        cuerpo.add(negrita("Estadística"), c);
        c.gridx = 1;
        cuerpo.add(negrita("Nivel (1 al 10)"), c);
        c.gridx = 2;
        c.anchor = GridBagConstraints.CENTER;
        cuerpo.add(negrita("Mejorar"), c);

        int fila = 2;
        for (String estadistica : Jugador.ESTADISTICAS) {
            c.gridy = fila++;
            c.gridx = 0;
            c.anchor = GridBagConstraints.WEST;
            cuerpo.add(new JLabel(estadistica), c);
            PanelNivel nivel = new PanelNivel();
            niveles.put(estadistica, nivel);
            c.gridx = 1;
            cuerpo.add(nivel, c);
            JButton mas = new JButton("+");
            mas.setBackground(Color.WHITE);
            mas.setOpaque(true);
            mas.setFocusPainted(false);
            mas.setPreferredSize(new Dimension(80, 24));
            botones.put(estadistica, mas);
            c.gridx = 2;
            c.anchor = GridBagConstraints.CENTER;
            cuerpo.add(mas, c);
        }

        lblCosto = new JLabel();
        c.gridy = fila++;
        c.gridx = 0;
        c.gridwidth = 3;
        c.anchor = GridBagConstraints.WEST;
        cuerpo.add(lblCosto, c);
        raiz.add(cuerpo, BorderLayout.CENTER);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.CENTER));
        pie.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        JButton cerrar = new JButton("Cerrar");
        cerrar.setBackground(Color.WHITE);
        cerrar.setOpaque(true);
        cerrar.setFocusPainted(false);
        cerrar.setPreferredSize(new Dimension(150, 30));
        cerrar.addActionListener(e -> dispose());
        pie.add(cerrar);
        raiz.add(pie, BorderLayout.SOUTH);
        setContentPane(raiz);
    }

    private void prepararAcciones() {
        cbJugador.addActionListener(e -> {
            numero = cbJugador.getSelectedIndex() + 1;
            refrescar();
        });
        for (final String estadistica : Jugador.ESTADISTICAS) {
            botones.get(estadistica).addActionListener(e -> {
                try {
                    juego.mejorarEstadistica(numero, estadistica);
                } catch (DOPOSoccerException ex) {
                    gui.mostrarError(this, ex);
                }
                refrescar();
            });
        }
    }

    private void refrescar() {
        Jugador j = juego.getJugador(numero);
        String pais = j.getPersonaje() == null ? "" : " (" + j.getPersonaje().getPais() + ")";
        lblEncabezado.setText("Mejora estadísticas - Jugador " + numero + pais);
        lblPuntos.setText("Puntos disponibles : " + j.getPuntos());
        lblCosto.setText("Costo de la siguiente mejora: " + j.getCostoSiguienteMejora() + " puntos");
        for (String estadistica : Jugador.ESTADISTICAS) {
            try {
                int nivel = j.getNivel(estadistica);
                niveles.get(estadistica).setNivel(nivel);
                botones.get(estadistica).setEnabled(nivel < Jugador.NIVEL_MAXIMO);
            } catch (DOPOSoccerException ex) {
                gui.mostrarError(this, ex);
            }
        }
    }

    private static JLabel negrita(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 12f));
        return l;
    }

    /** Diez cuadros; los azules son los niveles alcanzados. */
    private static class PanelNivel extends JPanel {
        private int nivel = 1;

        PanelNivel() {
            setPreferredSize(new Dimension(10 * 22, 20));
            setOpaque(false);
        }

        void setNivel(int nivel) {
            this.nivel = nivel;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            for (int i = 0; i < Jugador.NIVEL_MAXIMO; i++) {
                g.setColor(i < nivel ? new Color(20, 20, 255) : Color.WHITE);
                g.fillRect(i * 22, 2, 16, 16);
                g.setColor(Color.BLACK);
                g.drawRect(i * 22, 2, 16, 16);
            }
        }
    }
}
