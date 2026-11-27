package domain;

import java.util.Collections;
import java.util.List;

/** Rayo: tiro recto cubierto de electricidad. Electrocuta al rival (3 s). */
public class Camerun extends Personaje {

    public Camerun() {
        super("Camerún", "Rayo", 12, 3);
    }

    @Override
    public List<Balon> lanzarTiro(Balon balon, Jugador atacante, Cancha cancha) {
        double e = cancha.getEscala();
        balon.configurarTiro(atacante, atacante.getDireccionAtaque() * 15 * e, 0, true, 120, false);
        return Collections.emptyList();
    }

    @Override
    public void aplicarEfectoPoder(Jugador rival) {
        rival.aplicarEfecto(Jugador.EFECTO_ELECTROCUTADO, segundosEfecto);
    }
}
