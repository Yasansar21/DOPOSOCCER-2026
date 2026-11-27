package domain;

import java.util.Collections;
import java.util.List;

/** Aura Azul: tiro recto y horizontal a alta velocidad. Empuja al rival hacia su arco (1.5 s). */
public class CoreaDelSur extends Personaje {

    public CoreaDelSur() {
        super("Corea del Sur", "Aura Azul", 8, 1.5);
    }

    @Override
    public List<Balon> lanzarTiro(Balon balon, Jugador atacante, Cancha cancha) {
        double e = cancha.getEscala();
        balon.configurarTiro(atacante, atacante.getDireccionAtaque() * 18 * e, 0, true, 120, false);
        return Collections.emptyList();
    }

    @Override
    public void aplicarEfectoPoder(Jugador rival) {
        rival.aplicarEfecto(Jugador.EFECTO_EMPUJE, segundosEfecto);
    }
}
