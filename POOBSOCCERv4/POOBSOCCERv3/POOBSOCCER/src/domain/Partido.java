package domain;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Un partido de fútbol 2D entre dos jugadores. Por tiempo (con muerte súbita si
 * hay empate) o por goles. La lógica avanza con {@link #actualizarEstado()},
 * que se llama 60 veces por segundo desde la capa de presentación.
 */
public class Partido implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final int TICKS_POR_SEGUNDO = 60;
    public static final String TIEMPO = "TIEMPO";
    public static final String GOLES = "GOLES";
    public static final int PUNTOS_GANADOR = 100;
    public static final int PUNTOS_PERDEDOR = 25;
    public static final int MAX_MINUTOS = 90;
    public static final int MAX_GOLES = 99;
    private static final int TICKS_BANNER_GOL = 60;

    private final Jugador jugador1;
    private final Jugador jugador2;
    private final Cancha cancha;
    private final Balon balon;
    private final List<Balon> balonesFalsos = new ArrayList<>();
    private final String tipoPartido; // "TIEMPO" o "GOLES"
    private final int limite; // Minutos o cantidad de goles

    private int ticksTranscurridos;
    private int ticksRestantes;
    private boolean pausado;
    private boolean finalizado;
    private boolean muerteSubita;
    private int ticksGol;
    private Jugador ultimoGoleador;
    private Jugador ganador;
    private int puntosObtenidos1;
    private int puntosObtenidos2;

    public Partido(Jugador j1, Jugador j2, Cancha cancha, String tipoPartido, int limite) throws DOPOSoccerException {
        if (!TIEMPO.equals(tipoPartido) && !GOLES.equals(tipoPartido)) {
            throw new DOPOSoccerException(DOPOSoccerException.TIPO_INVALIDO, "Valor recibido: " + tipoPartido);
        }
        if (limite <= 0) {
            throw new DOPOSoccerException(DOPOSoccerException.VALOR_INVALIDO, "Valor recibido: " + limite);
        }
        if (j1 == null || j2 == null || j1.getPersonaje() == null || j2.getPersonaje() == null) {
            throw new DOPOSoccerException(DOPOSoccerException.PERSONAJE_NO_DISPONIBLE);
        }
        this.jugador1 = j1;
        this.jugador2 = j2;
        this.cancha = cancha;
        this.tipoPartido = tipoPartido;
        this.limite = limite;
        this.ticksRestantes = TIEMPO.equals(tipoPartido) ? limite * 60 * TICKS_POR_SEGUNDO : 0;
        j1.reiniciarParaPartido(cancha);
        j2.reiniciarParaPartido(cancha);
        this.balon = new Balon(cancha);
    }

    // ------------------------------------------------------------ control
    public void pausar() { if (!finalizado) { pausado = true; } }
    public void reanudar() { pausado = false; }

    /** Termina el partido en cualquier momento; gana quien tenga más goles. */
    public void terminar() {
        if (!finalizado) {
            finalizar();
        }
    }

    // ------------------------------------------------------------ acciones
    public void mover(int numJugador, String direccion) {
        if (puedeActuar()) {
            getJugador(numJugador).mover(direccion);
        }
    }

    public void saltar(int numJugador) {
        if (puedeActuar()) {
            getJugador(numJugador).saltar();
        }
    }

    public void activarPoder(int numJugador) {
        if (puedeActuar()) {
            getJugador(numJugador).activarPoder();
        }
    }

    /** Patea: si toca el balón solo lo impulsa (o lanza el tiro de poder); si no, daña al rival si lo alcanza. */
    public void patear(int numJugador) {
        if (!puedeActuar()) {
            return;
        }
        Jugador j = getJugador(numJugador);
        if (!j.puedePatear()) {
            return;
        }
        Jugador rival = getRival(j);
        j.iniciarPatada();
        double[] zona = j.getZonaPatada();
        double fuerza = 13 * cancha.getEscala();

        boolean toco = false;
        if (tocaZona(balon, zona)) {
            toco = true;
            if (j.isPoderActivo()) {
                ejecutarPoder(j);
            } else {
                balon.finalizarTiro();
                balon.impulsar(j.getMiraA() * fuerza, -9 * cancha.getEscala());
            }
        }
        for (Balon f : balonesFalsos) {
            if (tocaZona(f, zona)) {
                f.impulsar(j.getMiraA() * fuerza, -9 * cancha.getEscala());
            }
        }
        if (!toco && Geometria.rectangulosSeCruzan(zona, rival.getZonaCuerpo())) {
            j.patear(rival);
        }
    }

    // ------------------------------------------------------------ simulación
    /** Un tick de juego. No hace nada si el partido está en pausa o terminó. */
    public void actualizarEstado() {
        if (pausado || finalizado) {
            return;
        }
        ticksTranscurridos++;
        if (ticksGol > 0) {
            ticksGol--;
        }
        jugador1.actualizar(cancha);
        jugador2.actualizar(cancha);

        int gol = balon.mover(cancha);
        if (gol != Balon.SIN_GOL) {
            registrarGol(gol);
        } else {
            procesarContactos(balon);
        }
        actualizarFalsos();

        if (!finalizado && TIEMPO.equals(tipoPartido) && !muerteSubita && --ticksRestantes <= 0) {
            ticksRestantes = 0;
            if (jugador1.getGoles() != jugador2.getGoles()) {
                finalizar();
            } else {
                muerteSubita = true;
            }
        }
    }

    private void actualizarFalsos() {
        for (int i = balonesFalsos.size() - 1; i >= 0; i--) {
            Balon f = balonesFalsos.get(i);
            boolean entroAlArco = f.mover(cancha) != Balon.SIN_GOL;
            if (!entroAlArco) {
                procesarContactos(f);
                f.restarVida();
            }
            // Un balón falso que llega al arco desaparece: no cuenta gol ni sale volando de la cancha.
            if (entroAlArco || f.getTicksVida() <= 0) {
                balonesFalsos.remove(i);
            }
        }
    }

    private void registrarGol(int lado) {
        // El arco izquierdo lo defiende el jugador 1.
        Jugador anota = lado == Balon.GOL_IZQUIERDO ? jugador2 : jugador1;
        Jugador recibe = getRival(anota);
        anota.anotarGol();
        recibe.recibirGol();
        ultimoGoleador = anota;
        ticksGol = TICKS_BANNER_GOL;
        balonesFalsos.clear();
        jugador1.reiniciarPosicion(cancha);
        jugador2.reiniciarPosicion(cancha);
        balon.reiniciar(cancha.getAncho() / 2.0, cancha.getAlto() * 0.2);

        boolean porGoles = GOLES.equals(tipoPartido) && anota.getGoles() >= limite;
        if (porGoles || muerteSubita) {
            finalizar();
        }
    }

    private void procesarContactos(Balon b) {
        for (Jugador j : new Jugador[] {jugador1, jugador2}) {
            if (!toca(j, b)) {
                continue;
            }
            if (b.isTiroPoder()) {
                if (b.getDueno() != j) {
                    impactoPoder(b, j);
                }
            } else if (!b.isFalso() && j.isPoderActivo() && j.puedeMoverse()) {
                ejecutarPoder(j);
            } else {
                rebotar(j, b);
            }
        }
    }

    private void ejecutarPoder(Jugador j) {
        j.consumirPoder();
        balonesFalsos.clear();
        balonesFalsos.addAll(j.getPersonaje().lanzarTiro(balon, j, cancha));
    }

    private void impactoPoder(Balon b, Jugador rival) {
        Jugador atacante = b.getDueno();
        Personaje p = atacante.getPersonaje();
        rival.recibirDano(p.getDanoTiro() * atacante.getMultiplicadorKick());
        p.aplicarEfectoPoder(rival);
        b.finalizarTiro();
        b.setVelocidad(atacante.getDireccionAtaque() * 2 * cancha.getEscala(), -6 * cancha.getEscala());
        for (Balon f : balonesFalsos) {
            f.setTicksVida(Math.max(f.getTicksVida(), p.getTicksEfecto()));
        }
    }

    private boolean toca(Jugador j, Balon b) {
        double[] pies = j.getZonaPies();
        double dx = b.getX() - j.getCabezaX();
        double dy = b.getY() - j.getCabezaY();
        double r = b.getRadio() + j.getRadioCabeza();
        return dx * dx + dy * dy < r * r
                || Geometria.circuloToca(b.getX(), b.getY(), b.getRadio(), pies[0], pies[1], pies[2], pies[3]);
    }

    private boolean tocaZona(Balon b, double[] z) {
        return Geometria.circuloToca(b.getX(), b.getY(), b.getRadio(), z[0], z[1], z[2], z[3]);
    }

    /** Rebote del balón contra la cabeza o los pies de un jugador. */
    private void rebotar(Jugador j, Balon b) {
        double nx;
        double ny;
        double dx = b.getX() - j.getCabezaX();
        double dy = b.getY() - j.getCabezaY();
        double dist = Math.hypot(dx, dy);
        double r = b.getRadio() + j.getRadioCabeza();
        double px;
        double py;
        if (dist < r) {
            nx = dx / dist;
            ny = dy / dist;
            px = j.getCabezaX() + nx * r;
            py = j.getCabezaY() + ny * r;
        } else {
            double[] pies = j.getZonaPies();
            double cx = Geometria.limitar(b.getX(), pies[0], pies[2]);
            double cy = Geometria.limitar(b.getY(), pies[1], pies[3]);
            double ddx = b.getX() - cx;
            double ddy = b.getY() - cy;
            double d = Math.hypot(ddx, ddy);
            if (d == 0) {
                nx = 0;
                ny = -1;
            } else {
                nx = ddx / d;
                ny = ddy / d;
            }
            px = cx + nx * b.getRadio();
            py = cy + ny * b.getRadio();
        }
        b.setPosicion(px, py);
        double vx = b.getVelocidadX();
        double vy = b.getVelocidadY();
        double rel = (vx - j.getVelocidadX()) * nx + (vy - j.getVelocidadY()) * ny;
        if (rel < 0) {
            vx -= 1.8 * rel * nx;
            vy -= 1.8 * rel * ny;
        }
        double minimo = 6 * cancha.getEscala();
        double vn = vx * nx + vy * ny;
        if (vn < minimo) {
            vx += (minimo - vn) * nx;
            vy += (minimo - vn) * ny;
        }
        b.setVelocidad(vx, vy);
    }

    private void finalizar() {
        finalizado = true;
        pausado = false;
        if (jugador1.getGoles() > jugador2.getGoles()) {
            ganador = jugador1;
        } else if (jugador2.getGoles() > jugador1.getGoles()) {
            ganador = jugador2;
        }
        puntosObtenidos1 = ganador == jugador1 ? PUNTOS_GANADOR : PUNTOS_PERDEDOR;
        puntosObtenidos2 = ganador == jugador2 ? PUNTOS_GANADOR : PUNTOS_PERDEDOR;
        jugador1.ganarPuntos(puntosObtenidos1);
        jugador2.ganarPuntos(puntosObtenidos2);
    }

    // ------------------------------------------------------------ consultas
    private boolean puedeActuar() { return !pausado && !finalizado; }

    private Jugador getJugador(int numero) {
        if (numero == 1) {
            return jugador1;
        }
        if (numero == 2) {
            return jugador2;
        }
        throw new IllegalArgumentException("Jugador inexistente: " + numero);
    }

    private Jugador getRival(Jugador j) { return j == jugador1 ? jugador2 : jugador1; }

    public Jugador getJugador1() { return jugador1; }
    public Jugador getJugador2() { return jugador2; }
    public Balon getBalon() { return balon; }
    public List<Balon> getBalonesFalsos() { return new ArrayList<>(balonesFalsos); }
    public Cancha getCancha() { return cancha; }
    public String getTipoPartido() { return tipoPartido; }
    public int getLimite() { return limite; }
    public boolean isPausado() { return pausado; }
    public boolean isFinalizado() { return finalizado; }
    public boolean isMuerteSubita() { return muerteSubita; }
    public int getTicksGol() { return ticksGol; }
    public Jugador getUltimoGoleador() { return ultimoGoleador; }
    /** Ganador, o null si el partido terminó empatado. */
    public Jugador getGanador() { return ganador; }
    public int getPuntosObtenidos1() { return puntosObtenidos1; }
    public int getPuntosObtenidos2() { return puntosObtenidos2; }
    public int getSegundosRestantes() { return (int) Math.ceil(ticksRestantes / (double) TICKS_POR_SEGUNDO); }
    public int getSegundosTranscurridos() { return ticksTranscurridos / TICKS_POR_SEGUNDO; }
}
