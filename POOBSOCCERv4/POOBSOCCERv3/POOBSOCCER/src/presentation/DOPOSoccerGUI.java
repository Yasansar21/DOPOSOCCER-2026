package presentation;

import domain.DOPOSoccer;
import domain.DOPOSoccerException;
import domain.DOPOSoccerLog;
import domain.Partido;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Ventana principal de DOPOSoccer. Muestra la pantalla de configuración y la
 * pantalla de juego (CardLayout) y centraliza la presentación de errores.
 */
public class DOPOSoccerGUI extends JFrame {
    private static final String CONFIGURACION = "Configuracion";
    private static final String JUEGO = "Juego";

    private final DOPOSoccer juego;

    // interfaz
    private JPanel panelPrincipal;
    private CardLayout cardLayout;
    private PanelConfiguracion panelConfiguracion;
    private PanelJuego panelJuego;

    // Menú
    private JMenuItem itemAbrir;
    private JMenuItem itemSalir;

    public DOPOSoccerGUI() {
        juego = new DOPOSoccer();
        prepararElementos();
        prepararAcciones();
    }

    private void prepararElementos() {
        setTitle("DOPOsoccer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        // Un CardLayout que mide solo la tarjeta visible (la ventana se ajusta a cada pantalla).
        cardLayout = new CardLayout() {
            @Override
            public Dimension preferredLayoutSize(Container parent) {
                for (Component c : parent.getComponents()) {
                    if (c.isVisible()) {
                        return c.getPreferredSize();
                    }
                }
                return super.preferredLayoutSize(parent);
            }
        };
        panelPrincipal = new JPanel(cardLayout);
        panelConfiguracion = new PanelConfiguracion();
        panelJuego = new PanelJuego(this, juego);
        panelPrincipal.add(panelConfiguracion, CONFIGURACION);
        panelPrincipal.add(panelJuego, JUEGO);
        add(panelPrincipal);

        JMenuBar barra = new JMenuBar();
        JMenu menuArchivo = new JMenu("Archivo");
        itemAbrir = new JMenuItem("Abrir partida...");
        itemSalir = new JMenuItem("Salir");
        menuArchivo.add(itemAbrir);
        menuArchivo.addSeparator();
        menuArchivo.add(itemSalir);
        barra.add(menuArchivo);
        setJMenuBar(barra);

        getRootPane().setDefaultButton(panelConfiguracion.getBtnIniciar());
        pack();
        setLocationRelativeTo(null);
    }

    private void prepararAcciones() {
        // Iniciar partido
        panelConfiguracion.getBtnIniciar().addActionListener(e -> iniciarPartido());

        itemAbrir.addActionListener(e -> abrirPartida());

        // Salir
        itemSalir.addActionListener(e -> System.exit(0));

        // Si la ventana pierde el foco, soltar las teclas del juego.
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowLostFocus(WindowEvent e) {
                panelJuego.limpiarTeclas();
            }
        });
    }

    // ------------------------------------------------------------ navegación
    private void abrirPartida() {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Abrir partida DOPOsoccer");
        selector.setFileFilter(new FileNameExtensionFilter("Partida DOPOsoccer (*.dopo)", "dopo"));
        if (selector.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            juego.cargarPartida(selector.getSelectedFile().getAbsolutePath());
            irAJuego(juego.getPartidoActual());
        } catch (DOPOSoccerException ex) {
            mostrarError(ex);
        }
    }

    private void iniciarPartido() {
        try {
            Partido partido = juego.configurarPartido(panelConfiguracion.getModalidad(),
                    panelConfiguracion.getPerfil(), panelConfiguracion.getPersonaje1(),
                    panelConfiguracion.getPersonaje2(), panelConfiguracion.getTipoPartido(),
                    panelConfiguracion.getValor(), panelConfiguracion.getResolucion());
            irAJuego(partido);
        } catch (DOPOSoccerException ex) {
            mostrarError(ex);
        }
    }

    public void irAJuego(Partido partido) {
        setTitle("DOPOsoccer - Partido");
        getRootPane().setDefaultButton(null);
        itemAbrir.setEnabled(false);
        panelJuego.iniciar(partido);
        cardLayout.show(panelPrincipal, JUEGO);
        pack();
        setLocationRelativeTo(null);
    }

    public void irAConfiguracion() {
        panelJuego.detener();
        setTitle("DOPOsoccer");
        itemAbrir.setEnabled(true);
        cardLayout.show(panelPrincipal, CONFIGURACION);
        getRootPane().setDefaultButton(panelConfiguracion.getBtnIniciar());
        pack();
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------ errores (pantalla 6 de la maqueta)
    public void mostrarError(Exception e) {
        mostrarError(this, e);
    }

    public void mostrarError(Window ventana, Exception e) {
        DOPOSoccerLog.registrar("Error mostrado al usuario", e);
        String mensaje = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        String[] partes = mensaje.split("\n", 2);
        DialogoMensaje.mostrarError(ventana, partes[0], partes.length > 1 ? partes[1] : "");
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((hilo, error) ->
                DOPOSoccerLog.registrar("Excepción no controlada en " + hilo.getName(), error));
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception e) {
                DOPOSoccerLog.registrar("No se pudo fijar el aspecto de la interfaz", e);
            }
            new DOPOSoccerGUI().setVisible(true);
        });
    }
}
