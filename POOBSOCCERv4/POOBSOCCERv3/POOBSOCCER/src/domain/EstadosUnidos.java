package domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Ilusión: el balón se divide en 8 balones idénticos (7 falsos que desaparecen al
 * terminar el efecto). Confunde al rival (2.5 s).
 */
public class EstadosUnidos extends Personaje {
    private static final int FALSOS = 7;

    public EstadosUnidos() {
        super("Estados Unidos", "Ilusión", 6, 2.5);
    }

    @Override
    public List<Balon> lanzarTiro(Balon balon, Jugador atacante, Cancha cancha) {
        double e = cancha.getEscala();
        int dir = atacante.getDireccionAtaque();
        balon.configurarTiro(atacante, dir * 11 * e, -3 * e, false, 120, true);
        List<Balon> falsos = new ArrayList<>();
        for (int i = 0; i < FALSOS; i++) {
            Balon f = balon.copiaFalsa(getTicksEfecto());
            f.setVelocidad(dir * (7 + (i % 4) * 2) * e, (-9 + 2.5 * i) * e);
            falsos.add(f);
        }
        return falsos;
    }

    @Override
    public void aplicarEfectoPoder(Jugador rival) {
        rival.aplicarEfecto(Jugador.EFECTO_CONFUSION, segundosEfecto);
    }
}
