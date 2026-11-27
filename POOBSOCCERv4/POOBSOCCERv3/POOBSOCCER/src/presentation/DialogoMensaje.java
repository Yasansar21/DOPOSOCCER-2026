package presentation;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Cuadro de diálogo con el estilo de la maqueta: franja de título de color,
 * ícono a la izquierda, texto y botones de colores. Se usa para Pausa,
 * Fin del partido y Mensaje de error.
 */
public class DialogoMensaje extends JDialog {
    public static final Color AZUL_PAUSA = new Color(112, 226, 255);
    public static final Color AZUL_CLARO = new Color(181, 228, 255);
    public static final Color VERDE = new Color(144, 238, 144);
    public static final Color VERDE_FUERTE = new Color(80, 220, 80);
    public static final Color GRIS = new Color(190, 190, 190);

    private int resultado = -1;
    private final JPanel panelTexto = new JPanel();
    private final JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 0));
    private int numeroBotones = 0;

    public DialogoMensaje(Window dueno, String titulo, Color colorTitulo, Icon icono) {
        super(dueno, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBorder(BorderFactory.createLineBorder(Color.BLACK));

        JLabel encabezado = new JLabel(titulo);
        encabezado.setOpaque(true);
        encabezado.setBackground(colorTitulo);
        encabezado.setFont(encabezado.getFont().deriveFont(Font.PLAIN, 18f));
        encabezado.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        raiz.add(encabezado, BorderLayout.NORTH);

        JPanel cuerpo = new JPanel(new BorderLayout(18, 0));
        cuerpo.setBorder(BorderFactory.createEmptyBorder(22, 24, 8, 24));
        JLabel lblIcono = new JLabel(icono);
        lblIcono.setVerticalAlignment(JLabel.TOP);
        cuerpo.add(lblIcono, BorderLayout.WEST);
        panelTexto.setLayout(new BoxLayout(panelTexto, BoxLayout.Y_AXIS));
        cuerpo.add(panelTexto, BorderLayout.CENTER);
        raiz.add(cuerpo, BorderLayout.CENTER);

        panelBotones.setBorder(BorderFactory.createEmptyBorder(10, 0, 18, 0));
        raiz.add(panelBotones, BorderLayout.SOUTH);
        setContentPane(raiz);
    }

    /** Agrega una línea de texto (se ajusta al ancho del cuadro). */
    public DialogoMensaje texto(String texto, int estilo, float tamano) {
        String html = "<html><div style='width:290px'>" + texto.replace("&", "&amp;").replace("<", "&lt;")
                .replace("\n", "<br>") + "</div></html>";
        JLabel l = new JLabel(html);
        l.setFont(l.getFont().deriveFont(estilo, tamano));
        l.setAlignmentX(LEFT_ALIGNMENT);
        panelTexto.add(l);
        panelTexto.add(Box.createRigidArea(new Dimension(0, 6)));
        return this;
    }

    public DialogoMensaje componente(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        panelTexto.add(c);
        panelTexto.add(Box.createRigidArea(new Dimension(0, 6)));
        return this;
    }

    public DialogoMensaje boton(String texto, Color fondo) {
        final int indice = numeroBotones++;
        JButton b = new JButton(texto);
        b.setBackground(fondo);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setPreferredSize(new Dimension(150, 34));
        b.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1, true));
        b.addActionListener(e -> {
            resultado = indice;
            dispose();
        });
        panelBotones.add(b);
        if (indice == 0) {
            getRootPane().setDefaultButton(b);
        }
        return this;
    }

    /** Muestra el diálogo (bloquea hasta que se pulse un botón) y devuelve el índice del botón. */
    public int mostrar() {
        pack();
        setLocationRelativeTo(getOwner());
        setVisible(true);
        return resultado;
    }

    // --------------------------------------------------------- atajos
    public static void mostrarError(Window dueno, String titulo, String detalle) {
        DialogoMensaje d = new DialogoMensaje(dueno, "Error", AZUL_CLARO, new IconoMensaje(IconoMensaje.ERROR));
        d.texto(titulo, Font.BOLD, 15f);
        if (detalle != null && !detalle.isEmpty()) {
            d.texto(detalle, Font.PLAIN, 14f);
        }
        d.boton("Aceptar", GRIS).mostrar();
    }

    /** @return 0 si el usuario eligió Reanudar, 1 si eligió Terminar partido. */
    public static int mostrarPausa(Window dueno) {
        return new DialogoMensaje(dueno, "Pausa", AZUL_PAUSA, new IconoMensaje(IconoMensaje.INFORMACION))
                .texto("Juego en pausa", Font.PLAIN, 17f)
                .texto("El tiempo y los movimientos están detenidos", Font.PLAIN, 12f)
                .boton("Reanudar", VERDE)
                .boton("Terminar partido", GRIS)
                .mostrar();
    }
}
