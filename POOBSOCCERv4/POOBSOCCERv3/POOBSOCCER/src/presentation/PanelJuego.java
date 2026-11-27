package presentation;

import domain.DOPOSoccer;
import domain.DOPOSoccerException;
import domain.DOPOSoccerLog;
import domain.Jugador;
import domain.Maquina;
import domain.Partido;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.io.File;
import java.util.HashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Pantalla 2 de la maqueta: Juego en curso (cancha + información), con los
 * controles de cada jugador y los botones Pausar, Mejorar estadísticas,
 * Guardar y Terminar. Aquí viven los oyentes del teclado y el ciclo del juego.
 *
 * Teclas J1: A / D moverse, W saltar, F patear, G poder.
 * Teclas J2: flechas moverse, arriba saltar, K patear, L poder.
 */
public class PanelJuego extends JPanel {
    private static final double NANOS_POR_TICK = 1_000_000_000.0 / Partido.TICKS_POR_SEGUNDO;

    private final DOPOSoccerGUI gui;
    private final DOPOSoccer juego;
    private Partido partido;
    private Maquina maquina;
    private JLabel etiquetaControlesJ2;

    private PanelCancha panelCancha;
    private JButton btnPausar;
    private JButton btnMejorar;
    private JButton btnGuardar;
    private JButton btnTerminar;

    private Timer temporizador;
    private long ultimoInstante;
    private double acumulado;

    private final Set<Integer> teclasPresionadas = new HashSet<>();
    private final Set<Integer> teclasNuevas = new HashSet<>();
    private KeyEventDispatcher despachador;
    private boolean finMostrado;

    public PanelJuego(DOPOSoccerGUI gui, DOPOSoccer juego) {
        this.gui = gui;
        this.juego = juego;
        prepararElementos();
        prepararAcciones();
    }

    private void prepararElementos() {
        setLayout(new BorderLayout());
        panelCancha = new PanelCancha();
        add(panelCancha, BorderLayout.CENTER);

        JPanel sur = new JPanel();
        sur.setLayout(new BoxLayout(sur, BoxLayout.Y_AXIS));
        sur.setBorder(BorderFactory.createEmptyBorder(8, 14, 10, 14));

        JPanel controles = new JPanel(new GridLayout(1, 2, 10, 0));
        JLabel c1 = new JLabel("J1: A / D moverse, W saltar, F patear, G poder");
        etiquetaControlesJ2 = new JLabel("J2: flechas moverse, arriba saltar, K patear, L poder", JLabel.RIGHT);
        c1.setFont(c1.getFont().deriveFont(Font.PLAIN, 12f));
        etiquetaControlesJ2.setFont(etiquetaControlesJ2.getFont().deriveFont(Font.PLAIN, 12f));
        controles.add(c1);
        controles.add(etiquetaControlesJ2);
        sur.add(controles);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 8));
        btnPausar = crearBoton("Pausar");
        btnMejorar = crearBoton("Mejorar estadísticas");
        btnGuardar = crearBoton("Guardar");
        btnTerminar = crearBoton("Terminar");
        botones.add(btnPausar);
        botones.add(btnMejorar);
        botones.add(btnGuardar);
        botones.add(btnTerminar);
        sur.add(botones);
        add(sur, BorderLayout.SOUTH);

        temporizador = new Timer(8, e -> tick());
        despachador = this::procesarEvento;
    }

    private JButton crearBoton(String texto) {
        JButton b = new JButton(texto);
        b.setFocusable(false); // para que el teclado siga siendo del juego
        b.setBackground(Color.WHITE);
        b.setOpaque(true);
        b.setPreferredSize(new Dimension(170, 28));
        return b;
    }

    private void prepararAcciones() {
        btnPausar.addActionListener(e -> pausar());
        btnMejorar.addActionListener(e -> mejorarEstadisticas());
        btnGuardar.addActionListener(e -> guardar());
        btnTerminar.addActionListener(e -> terminar());
    }

    // ------------------------------------------------------------ ciclo de vida
    public void iniciar(Partido nuevo) {
        this.partido = nuevo;
        maquina = juego.getMaquinaActual();
        etiquetaControlesJ2.setText(maquina == null
                ? "J2: flechas moverse, arriba saltar, K patear, L poder"
                : "J2: máquina (perfil " + juego.getPerfilMaquina() + ")");
        this.finMostrado = false;
        panelCancha.setPartido(nuevo);
        teclasPresionadas.clear();
        teclasNuevas.clear();
        acumulado = 0;
        ultimoInstante = System.nanoTime();
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(despachador);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(despachador);
        temporizador.start();
    }

    public void detener() {
        temporizador.stop();
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(despachador);
        teclasPresionadas.clear();
        teclasNuevas.clear();
    }

    /** Se llama cuando la ventana pierde el foco para no dejar teclas "pegadas". */
    public void limpiarTeclas() {
        teclasPresionadas.clear();
        teclasNuevas.clear();
    }

    // ------------------------------------------------------------ oyente de teclado
    private static boolean esTeclaDeJuego(int k) {
        return k == KeyEvent.VK_A || k == KeyEvent.VK_D || k == KeyEvent.VK_W || k == KeyEvent.VK_F
                || k == KeyEvent.VK_G || k == KeyEvent.VK_LEFT || k == KeyEvent.VK_RIGHT
                || k == KeyEvent.VK_UP || k == KeyEvent.VK_K || k == KeyEvent.VK_L
                || k == KeyEvent.VK_ESCAPE;
    }

    private boolean procesarEvento(KeyEvent e) {
        if (partido == null || !temporizador.isRunning() || partido.isPausado() || !isShowing()) {
            return false;
        }
        int k = e.getKeyCode();
        if (!esTeclaDeJuego(k)) {
            return false;
        }
        if (e.getID() == KeyEvent.KEY_PRESSED) {
            if (teclasPresionadas.add(k)) {
                teclasNuevas.add(k); // pulsación nueva (patear y poder no se repiten al mantener)
            }
        } else if (e.getID() == KeyEvent.KEY_RELEASED) {
            teclasPresionadas.remove(k);
        }
        return true;
    }

    private void procesarTeclas() {
        moverJugador(1, KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W);
        if (maquina == null) {
            moverJugador(2, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP);
        }
        if (teclasNuevas.contains(KeyEvent.VK_F)) {
            partido.patear(1);
        }
        if (teclasNuevas.contains(KeyEvent.VK_G)) {
            partido.activarPoder(1);
        }
        if (maquina == null && teclasNuevas.contains(KeyEvent.VK_K)) {
            partido.patear(2);
        }
        if (maquina == null && teclasNuevas.contains(KeyEvent.VK_L)) {
            partido.activarPoder(2);
        }
        if (teclasNuevas.contains(KeyEvent.VK_ESCAPE)) {
            SwingUtilities.invokeLater(this::pausar);
        }
        teclasNuevas.clear();
    }

    private void moverJugador(int numero, int izquierda, int derecha, int salto) {
        boolean izq = teclasPresionadas.contains(izquierda);
        boolean der = teclasPresionadas.contains(derecha);
        if (izq && !der) {
            partido.mover(numero, Jugador.IZQUIERDA);
        } else if (der && !izq) {
            partido.mover(numero, Jugador.DERECHA);
        }
        if (teclasPresionadas.contains(salto)) {
            partido.saltar(numero);
        }
    }

    // ------------------------------------------------------------ ciclo del juego
    private void tick() {
        try {
            long ahora = System.nanoTime();
            acumulado += ahora - ultimoInstante;
            ultimoInstante = ahora;
            if (partido.isPausado() || partido.isFinalizado()) {
                acumulado = 0;
                return;
            }
            int pasos = 0;
            while (acumulado >= NANOS_POR_TICK && pasos < 5 && !partido.isFinalizado()) {
                procesarTeclas();
                if (maquina != null) {
                    maquina.actuar(partido);
                }
                partido.actualizarEstado();
                acumulado -= NANOS_POR_TICK;
                pasos++;
            }
            if (pasos == 5) {
                acumulado = 0; // el equipo no da abasto: no acumular retraso
            }
            panelCancha.repaint();
            if (partido.isFinalizado() && !finMostrado) {
                finMostrado = true;
                SwingUtilities.invokeLater(this::mostrarFin);
            }
        } catch (RuntimeException ex) {
            temporizador.stop();
            DOPOSoccerLog.registrar("Error inesperado en el ciclo del juego", ex);
            gui.mostrarError(ex);
        }
    }

    // ------------------------------------------------------------ botones
    private void pausar() {
        if (partido == null || partido.isFinalizado() || partido.isPausado()) {
            return;
        }
        partido.pausar();
        limpiarTeclas();
        panelCancha.repaint();
        int opcion = DialogoMensaje.mostrarPausa(gui);
        if (opcion == 1) {
            partido.reanudar();
            terminar();
        } else {
            reanudar();
        }
    }

    private void reanudar() {
        limpiarTeclas();
        ultimoInstante = System.nanoTime();
        acumulado = 0;
        partido.reanudar();
    }

    private void mejorarEstadisticas() {
        if (partido == null || partido.isFinalizado() || partido.isPausado()) {
            return;
        }
        partido.pausar();
        limpiarTeclas();
        new DialogoMejoras(gui, juego, gui).setVisible(true);
        reanudar();
    }

    private void guardar() {
        if (partido == null || partido.isFinalizado() || partido.isPausado()) {
            return;
        }
        partido.pausar();
        limpiarTeclas();
        try {
            JFileChooser selector = new JFileChooser();
            selector.setDialogTitle("Guardar partida DOPOsoccer");
            selector.setFileFilter(new FileNameExtensionFilter("Partida DOPOsoccer (*.dopo)", "dopo"));
            selector.setSelectedFile(new File("partida.dopo"));
            if (selector.showSaveDialog(gui) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            File archivo = selector.getSelectedFile();
            if (!archivo.getName().toLowerCase().endsWith(".dopo")) {
                archivo = new File(archivo.getParentFile(), archivo.getName() + ".dopo");
            }
            if (archivo.exists() && JOptionPane.showConfirmDialog(gui,
                    "El archivo ya existe. ¿Quieres reemplazarlo?", "Confirmar reemplazo",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            juego.guardarPartida(archivo.getAbsolutePath());
            new DialogoMensaje(gui, "Partida guardada", DialogoMensaje.VERDE,
                    new IconoMensaje(IconoMensaje.INFORMACION))
                    .texto("La partida se guardó correctamente.", Font.PLAIN, 14f)
                    .boton("Aceptar", DialogoMensaje.VERDE_FUERTE)
                    .mostrar();
        } catch (DOPOSoccerException ex) {
            gui.mostrarError(ex);
        } finally {
            reanudar();
        }
    }

    private void terminar() {
        if (partido == null || partido.isFinalizado()) {
            return;
        }
        partido.terminar();
        panelCancha.repaint();
        if (!finMostrado) {
            finMostrado = true;
            mostrarFin();
        }
    }

    /** Pantalla 5 de la maqueta: Fin del partido (ganador y puntos). */
    private void mostrarFin() {
        temporizador.stop();
        limpiarTeclas();
        Jugador ganador = partido.getGanador();
        String quien = ganador == null ? "Empate"
                : "Jugador " + ganador.getNumero() + " (" + ganador.getPersonaje().getPais() + ")";
        JPanel puntos = new JPanel(new GridLayout(1, 2, 20, 0));
        puntos.setOpaque(false);
        puntos.add(new JLabel("Jugador 1: " + partido.getPuntosObtenidos1() + " puntos"));
        puntos.add(new JLabel("Jugador 2: " + partido.getPuntosObtenidos2() + " puntos"));
        new DialogoMensaje(gui, "Fin del partido", DialogoMensaje.AZUL_CLARO,
                new IconoMensaje(IconoMensaje.INFORMACION))
                .texto("¡Fin del partido!", Font.BOLD, 20f)
                .texto("Ganador: " + quien, Font.BOLD, 13f)
                .texto("Marcador : " + partido.getJugador1().getGoles() + " - "
                        + partido.getJugador2().getGoles(), Font.PLAIN, 12f)
                .texto("Puntos obtenidos:", Font.BOLD, 15f)
                .componente(puntos)
                .boton("Aceptar", DialogoMensaje.VERDE_FUERTE)
                .mostrar();
        gui.irAConfiguracion();
    }
}
