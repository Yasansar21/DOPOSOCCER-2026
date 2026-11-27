package presentation;

import domain.DOPOSoccer;
import domain.FactoryPersonajes;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * Pantalla 1 de la maqueta: Configuración del juego (ventana principal).
 * Modalidad, perfil de la máquina, personajes, tipo de partido, minutos/goles,
 * resolución de la cancha y botón "Iniciar partido".
 */
public class PanelConfiguracion extends JPanel {
    private JComboBox<String> cbModalidad;
    private JComboBox<String> cbPerfil;
    private JComboBox<String> cbPersonaje1;
    private JComboBox<String> cbPersonaje2;
    private JComboBox<String> cbTipo;
    private JTextField txtValor;
    private JLabel lblValor;
    private JComboBox<String> cbResolucion;
    private JButton btnIniciar;

    public PanelConfiguracion() {
        prepararElementos();
        prepararAcciones();
    }

    private void prepararElementos() {
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(14, 40, 24, 40));
        setPreferredSize(new Dimension(560, 600));

        JLabel titulo = new JLabel("DOPOsoccer", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.PLAIN, 40f));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 18, 0);
        add(titulo, c);

        cbModalidad = new JComboBox<>(DOPOSoccer.MODALIDADES);
        cbPerfil = new JComboBox<>(DOPOSoccer.PERFILES_MAQUINA);
        cbPerfil.setEnabled(false);
        String[] paises = FactoryPersonajes.nombres().toArray(new String[0]);
        cbPersonaje1 = new JComboBox<>(paises);
        cbPersonaje2 = new JComboBox<>(paises);
        if (paises.length > 1) {
            cbPersonaje2.setSelectedIndex(1);
        }
        cbTipo = new JComboBox<>(DOPOSoccer.TIPOS_PARTIDO);
        txtValor = new JTextField("1");
        lblValor = new JLabel("Minutos por partido");
        cbResolucion = new JComboBox<>(domain.Cancha.RESOLUCIONES);
        cbResolucion.setSelectedItem(domain.Cancha.RESOLUCION_POR_DEFECTO);

        agregarFila(1, new JLabel("Modalidad:"), cbModalidad);
        agregarFila(2, new JLabel("Perfil de la máquina:"), cbPerfil);
        agregarFila(3, new JLabel("Personaje jugador 1:"), cbPersonaje1);
        agregarFila(4, new JLabel("Personaje jugador 2:"), cbPersonaje2);
        agregarFila(5, new JLabel("Tipo de partido:"), cbTipo);
        agregarFila(6, lblValor, txtValor);
        agregarFila(7, new JLabel("Resolución de la cancha:"), cbResolucion);

        btnIniciar = new JButton("Iniciar partido");
        btnIniciar.setFont(btnIniciar.getFont().deriveFont(Font.PLAIN, 20f));
        btnIniciar.setBackground(new Color(190, 250, 120));
        btnIniciar.setOpaque(true);
        btnIniciar.setFocusPainted(false);
        btnIniciar.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY));
        btnIniciar.setPreferredSize(new Dimension(220, 44));
        c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 8;
        c.gridwidth = 2;
        c.insets = new Insets(20, 0, 0, 0);
        add(btnIniciar, c);
    }

    private void agregarFila(int fila, JLabel etiqueta, javax.swing.JComponent campo) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = fila;
        c.insets = new Insets(9, 0, 9, 0);
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 0.45;
        add(etiqueta, c);
        c.gridx = 1;
        c.weightx = 0.55;
        c.fill = GridBagConstraints.HORIZONTAL;
        add(campo, c);
    }

    private void prepararAcciones() {
        // El perfil de la máquina solo aplica en la modalidad Jugador vs Máquina.
        cbModalidad.addActionListener(e ->
                cbPerfil.setEnabled(DOPOSoccer.JUGADOR_VS_MAQUINA.equals(cbModalidad.getSelectedItem())));
        // El campo cambia de significado según el tipo de partido.
        cbTipo.addActionListener(e -> {
            boolean porTiempo = DOPOSoccer.POR_TIEMPO.equals(cbTipo.getSelectedItem());
            lblValor.setText(porTiempo ? "Minutos por partido" : "Goles para ganar");
            txtValor.setText(porTiempo ? "1" : "3");
        });
    }

    public JButton getBtnIniciar() { return btnIniciar; }
    public String getModalidad() { return (String) cbModalidad.getSelectedItem(); }
    public String getPerfil() { return (String) cbPerfil.getSelectedItem(); }
    public String getPersonaje1() { return (String) cbPersonaje1.getSelectedItem(); }
    public String getPersonaje2() { return (String) cbPersonaje2.getSelectedItem(); }
    public String getTipoPartido() { return (String) cbTipo.getSelectedItem(); }
    public String getValor() { return txtValor.getText(); }
    public String getResolucion() { return (String) cbResolucion.getSelectedItem(); }
}
