package domain;

import java.util.Collections;
import java.util.List;

/** Tornado: remolino a ras de suelo que rebota rápidamente. Deja al rival inconsciente (3 s). */
public class Nigeria extends Personaje {

    public Nigeria() {
        super("Nigeria", "Tornado", 8, 3);
    }

    @Override
    public List<Balon> lanzarTiro(Balon balon, Jugador atacante, Cancha cancha) {
        double e = cancha.getEscala();
        balon.setPosicion(balon.getX(), cancha.getSuelo() - balon.getRadio());
        balon.configurarTiro(atacante, atacante.getDireccionAtaque() * 13 * e, -3 * e, false, 180, false);
        return Collections.emptyList();
    }

    @Override
    public void aplicarEfectoPoder(Jugador rival) {
        rival.aplicarEfecto(Jugador.EFECTO_INCONSCIENTE, segundosEfecto);
    }
}
