package domain;

import java.util.List;
import java.io.Serializable;

/**
 * Un personaje representa a un país y tiene un tiro de poder único.
 * danoReal es el daño tomado de Head Soccer Wiki (8, 12, 8, 6); el daño del
 * tiro en DOPOSoccer es danoReal x 5 (Anexo 1 del enunciado).
 */
public abstract class Personaje implements Serializable {
    private static final long serialVersionUID = 1L;
    protected String pais;
    protected String nombrePoder;
    protected double danoReal;
    protected double segundosEfecto;

    public Personaje(String pais, String nombrePoder, double danoReal, double segundosEfecto) {
        this.pais = pais;
        this.nombrePoder = nombrePoder;
        this.danoReal = danoReal;
        this.segundosEfecto = segundosEfecto;
    }

    public String getPais() { return pais; }
    public String getNombrePoder() { return nombrePoder; }
    public double getDanoReal() { return danoReal; }
    public double getDanoTiro() { return danoReal * 5; }
    public double getSegundosEfecto() { return segundosEfecto; }
    public int getTicksEfecto() { return (int) Math.round(segundosEfecto * Partido.TICKS_POR_SEGUNDO); }

    /**
     * Convierte el balón en el tiro de poder del personaje.
     * @return balones adicionales (falsos) que genera el poder; vacío si no hay
     */
    public abstract List<Balon> lanzarTiro(Balon balon, Jugador atacante, Cancha cancha);

    /** Cada personaje define el efecto de su poder sobre el rival (reemplaza el efecto previo). */
    public abstract void aplicarEfectoPoder(Jugador rival);

    @Override
    public String toString() { return pais; }
}
