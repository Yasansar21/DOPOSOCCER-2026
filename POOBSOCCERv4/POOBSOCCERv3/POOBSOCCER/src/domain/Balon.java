package domain;

/**
 * Balón: afectado por la gravedad, rebota en el suelo, los arcos y los bordes.
 * También puede ser un "tiro de poder" (sin gravedad, rápido, con dueño) o un
 * balón falso (poder de Estados Unidos).
 */
public class Balon implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    public static final int SIN_GOL = 0;
    public static final int GOL_IZQUIERDO = -1;
    public static final int GOL_DERECHO = 1;

    private static final double GRAVEDAD = 0.45;
    private static final double REBOTE_SUELO = 0.72;
    private static final double REBOTE_PARED = 0.85;
    private static final double REBOTE_TRAVESANO = 0.70;
    private static final double VELOCIDAD_MAXIMA = 22;

    private double x;
    private double y;
    private double velocidadX;
    private double velocidadY;
    private final double radio;
    private final double escala;

    private boolean tiroPoder;
    private boolean sinGravedad;
    private boolean terminaAlRebotarSuelo;
    private int ticksTiro;
    private Jugador dueno;

    private boolean falso;
    private int ticksVida;

    public Balon(Cancha cancha) {
        this.escala = cancha.getEscala();
        this.radio = 16 * escala;
        reiniciar(cancha.getAncho() / 2.0, cancha.getAlto() * 0.2);
    }

    /** Copia idéntica del balón (se usa para los balones falsos). */
    public Balon copiaFalsa(int ticksVida) {
        Balon f = new Balon(this.escala, this.radio);
        f.x = x;
        f.y = y;
        f.falso = true;
        f.ticksVida = ticksVida;
        return f;
    }

    private Balon(double escala, double radio) {
        this.escala = escala;
        this.radio = radio;
    }

    public void reiniciar(double nuevoX, double nuevoY) {
        x = nuevoX;
        y = nuevoY;
        velocidadX = 0;
        velocidadY = 0;
        finalizarTiro();
    }

    public void impulsar(double fuerzaX, double fuerzaY) {
        velocidadX = fuerzaX;
        velocidadY = fuerzaY;
    }

    /** Convierte el balón en un tiro de poder. */
    public void configurarTiro(Jugador duenoTiro, double vx, double vy, boolean sinGrav,
                               int ticksMax, boolean terminaAlRebotar) {
        this.dueno = duenoTiro;
        this.tiroPoder = true;
        this.velocidadX = vx;
        this.velocidadY = vy;
        this.sinGravedad = sinGrav;
        this.ticksTiro = ticksMax;
        this.terminaAlRebotarSuelo = terminaAlRebotar;
    }

    public void finalizarTiro() {
        tiroPoder = false;
        sinGravedad = false;
        terminaAlRebotarSuelo = false;
        ticksTiro = 0;
    }

    /** Avanza un tick. Devuelve GOL_IZQUIERDO, GOL_DERECHO o SIN_GOL. */
    public int mover(Cancha cancha) {
        if (!sinGravedad) {
            velocidadY += GRAVEDAD * escala;
        }
        boolean enSuelo = y + radio >= cancha.getSuelo() - 0.5;
        velocidadX *= enSuelo ? 0.985 : 0.9995;
        if (!tiroPoder) {
            double max = VELOCIDAD_MAXIMA * escala;
            double v = Math.hypot(velocidadX, velocidadY);
            if (v > max) {
                velocidadX *= max / v;
                velocidadY *= max / v;
            }
        }
        x += velocidadX;
        y += velocidadY;

        if (tiroPoder && --ticksTiro <= 0) {
            finalizarTiro();
        }
        // techo
        if (y - radio < 0) {
            y = radio;
            velocidadY = Math.abs(velocidadY) * REBOTE_PARED;
            finalizarTiro();
        }
        // suelo
        if (y + radio > cancha.getSuelo()) {
            y = cancha.getSuelo() - radio;
            double rebote = (tiroPoder && !terminaAlRebotarSuelo) ? 0.92 : REBOTE_SUELO;
            if (Math.abs(velocidadY) < 1.5 * escala && !tiroPoder) {
                velocidadY = 0;
            } else {
                velocidadY = -velocidadY * rebote;
            }
            if (tiroPoder && terminaAlRebotarSuelo) {
                finalizarTiro();
            }
        }
        // arcos (travesaños)
        colisionTravesano(cancha, 0, cancha.getAnchoArco());
        colisionTravesano(cancha, cancha.getAncho() - cancha.getAnchoArco(), cancha.getAncho());

        // bordes laterales y goles
        double yTravesano = cancha.getYTravesano();
        if (x - radio <= 0) {
            if (y > yTravesano) {
                return GOL_IZQUIERDO;
            }
            x = radio;
            velocidadX = Math.abs(velocidadX) * REBOTE_PARED;
            finalizarTiro();
        } else if (x + radio >= cancha.getAncho()) {
            if (y > yTravesano) {
                return GOL_DERECHO;
            }
            x = cancha.getAncho() - radio;
            velocidadX = -Math.abs(velocidadX) * REBOTE_PARED;
            finalizarTiro();
        }
        return SIN_GOL;
    }

    private void colisionTravesano(Cancha c, double x0, double x1) {
        double top = c.getYTravesano();
        double bottom = top + c.getGrosorTravesano();
        double cx = Geometria.limitar(x, x0, x1);
        double cy = Geometria.limitar(y, top, bottom);
        double dx = x - cx;
        double dy = y - cy;
        double d2 = dx * dx + dy * dy;
        if (d2 >= radio * radio) {
            return;
        }
        if (d2 == 0) {
            y = top - radio;
            velocidadY = -Math.abs(velocidadY) * REBOTE_TRAVESANO;
        } else {
            double d = Math.sqrt(d2);
            double nx = dx / d;
            double ny = dy / d;
            x = cx + nx * radio;
            y = cy + ny * radio;
            double punto = velocidadX * nx + velocidadY * ny;
            if (punto < 0) {
                velocidadX -= (1 + REBOTE_TRAVESANO) * punto * nx;
                velocidadY -= (1 + REBOTE_TRAVESANO) * punto * ny;
            }
        }
        finalizarTiro();
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getVelocidadX() { return velocidadX; }
    public double getVelocidadY() { return velocidadY; }
    public double getRadio() { return radio; }
    public boolean isTiroPoder() { return tiroPoder; }
    public Jugador getDueno() { return dueno; }
    public boolean isFalso() { return falso; }
    public int getTicksVida() { return ticksVida; }

    public void setPosicion(double nx, double ny) { x = nx; y = ny; }
    public void setVelocidad(double vx, double vy) { velocidadX = vx; velocidadY = vy; }
    public void setTicksVida(int ticks) { ticksVida = ticks; }
    public void restarVida() { ticksVida--; }
}
