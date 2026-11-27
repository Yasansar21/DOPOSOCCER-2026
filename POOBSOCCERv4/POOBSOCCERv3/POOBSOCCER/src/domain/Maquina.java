package domain;

import java.io.Serializable;

/** Control sencillo del jugador 2 cuando se elige jugar contra la máquina. */
public class Maquina implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String perfil;
    private int ticks;

    public Maquina(String perfil) {
        this.perfil = perfil;
    }

    /** Decide una acción sencilla para el jugador 2 en cada paso del partido. */
    public void actuar(Partido partido) {
        ticks++;
        int espera = "Torpe".equals(perfil) ? 9 : "Defensiva".equals(perfil) ? 3 : 1;
        if (ticks % espera != 0) return;

        Jugador maquina = partido.getJugador2();
        Balon balon = partido.getBalon();
        double distanciaX = balon.getX() - maquina.getX();
        double distanciaY = balon.getY() - maquina.getCabezaY();

        if (distanciaX < -24) {
            partido.mover(2, Jugador.IZQUIERDA);
        } else if (distanciaX > 24) {
            partido.mover(2, Jugador.DERECHA);
        }
        if (Math.abs(distanciaX) < 115 && distanciaY < -35) partido.saltar(2);
        if (maquina.getBarraPoder() >= Jugador.BARRA_MAXIMA) partido.activarPoder(2);
        if (Math.abs(distanciaX) < 105 && Math.abs(distanciaY) < 100) partido.patear(2);
    }
}
