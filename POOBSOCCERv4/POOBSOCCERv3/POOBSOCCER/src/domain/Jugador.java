package domain;

/**
 * Jugador: personaje elegido, goles, vida, barra de poder, poder activo,
 * estadísticas (speed, jump, kick, survival) y puntos acumulados.
 * El jugador (con sus puntos y estadísticas) vive entre partidos; el personaje
 * se escoge antes de cada partido.
 */
public class Jugador implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final String IZQUIERDA = "IZQUIERDA";
    public static final String DERECHA = "DERECHA";

    public static final String SPEED = "Speed";
    public static final String JUMP = "Jump";
    public static final String KICK = "Kick";
    public static final String SURVIVAL = "Survival";
    public static final String[] ESTADISTICAS = {SPEED, JUMP, KICK, SURVIVAL};

    public static final String EFECTO_EMPUJE = "Empuje";
    public static final String EFECTO_ELECTROCUTADO = "Electrocutado";
    public static final String EFECTO_INCONSCIENTE = "Inconsciente";
    public static final String EFECTO_CONFUSION = "Confusión";

    public static final int NIVEL_MAXIMO = 10;
    public static final double VIDA_BASE = 100;
    public static final double DANO_PATADA = 10;
    public static final long COSTO_BASE_MEJORA = 500;
    public static final int SEGUNDOS_ATURDIMIENTO = 3;
    public static final double BARRA_MAXIMA = 100;

    // Geometría (a escala 1 = cancha de 1024 px de ancho)
    public static final double RADIO_CABEZA = 34;
    public static final double ALTO_PIES = 12;
    public static final double MEDIO_ANCHO_PIES = 30;
    public static final double ALCANCE_PIE = 42;
    private static final double GRAVEDAD = 0.6;
    private static final double VELOCIDAD_BASE = 5;
    private static final double SALTO_BASE = 14;
    private static final double VELOCIDAD_EMPUJE = 10;
    private static final double IMPULSO_INCONSCIENTE = 12;
    private static final int TICKS_PATADA = 12;
    private static final int TICKS_ENFRIAMIENTO = 30;

    private final int numero;
    private Personaje personaje;

    private double x;
    private double y;
    private double velocidadX;
    private double velocidadY;
    private boolean enSuelo = true;
    private int direccionPendiente;
    private int miraA;
    private double escala = 1;

    private int goles;
    private double vidaActual;
    private double barraPoder;
    private boolean poderActivo;
    private int ticksAturdido;
    private String efecto;
    private int ticksEfecto;
    private int ticksPatada;
    private int ticksEnfriamiento;

    // Estadísticas
    private int speed = 1;
    private int jump = 1;
    private int kick = 1;
    private int survival = 1;
    private long puntos;
    private int mejorasCompradas;

    public Jugador(int numero) {
        if (numero != 1 && numero != 2) {
            throw new IllegalArgumentException("El número de jugador debe ser 1 o 2");
        }
        this.numero = numero;
        this.miraA = getDireccionAtaque();
        this.vidaActual = getVidaMaxima();
    }

    // ------------------------------------------------------------ partido
    public void reiniciarParaPartido(Cancha cancha) {
        goles = 0;
        vidaActual = getVidaMaxima();
        barraPoder = 0;
        poderActivo = false;
        ticksAturdido = 0;
        efecto = null;
        ticksEfecto = 0;
        ticksPatada = 0;
        ticksEnfriamiento = 0;
        reiniciarPosicion(cancha);
    }

    /** Después de cada gol los personajes vuelven a su posición inicial. */
    public void reiniciarPosicion(Cancha cancha) {
        escala = cancha.getEscala();
        x = numero == 1 ? cancha.getAncho() * 0.25 : cancha.getAncho() * 0.75;
        y = cancha.getSuelo();
        velocidadX = 0;
        velocidadY = 0;
        enSuelo = true;
        direccionPendiente = 0;
        miraA = getDireccionAtaque();
    }

    /** Un tick de juego (1/60 s). */
    public void actualizar(Cancha cancha) {
        barraPoder = Math.min(BARRA_MAXIMA, barraPoder + BARRA_MAXIMA / (10.0 * Partido.TICKS_POR_SEGUNDO));
        if (ticksPatada > 0) {
            ticksPatada--;
        }
        if (ticksEnfriamiento > 0) {
            ticksEnfriamiento--;
        }
        if (ticksEfecto > 0 && --ticksEfecto == 0) {
            efecto = null;
        }
        if (ticksAturdido > 0 && --ticksAturdido == 0) {
            vidaActual = getVidaMaxima();
        }

        double vx = 0;
        if (EFECTO_EMPUJE.equals(efecto)) {
            vx = -getDireccionAtaque() * VELOCIDAD_EMPUJE * escala;
        } else if (puedeMoverse()) {
            vx = direccionPendiente * getVelocidad();
        }
        direccionPendiente = 0;
        velocidadX = vx;
        x = Geometria.limitar(x + vx, RADIO_CABEZA * escala, cancha.getAncho() - RADIO_CABEZA * escala);

        if (!enSuelo) {
            velocidadY += GRAVEDAD * escala;
            y += velocidadY;
            if (y >= cancha.getSuelo()) {
                y = cancha.getSuelo();
                velocidadY = 0;
                enSuelo = true;
            }
            double alto = getAltoTotal();
            if (y - alto < 0) {
                y = alto;
                velocidadY = Math.max(velocidadY, 0);
            }
        }
    }

    // ------------------------------------------------------------ acciones
    public void mover(String direccion) {
        if (!puedeMoverse()) {
            return;
        }
        if (IZQUIERDA.equals(direccion)) {
            direccionPendiente = -1;
            miraA = -1;
        } else if (DERECHA.equals(direccion)) {
            direccionPendiente = 1;
            miraA = 1;
        } else {
            throw new IllegalArgumentException("Dirección desconocida: " + direccion);
        }
    }

    public void saltar() {
        if (puedeSaltar() && enSuelo) {
            velocidadY = -SALTO_BASE * escala * Math.sqrt(1 + 0.10 * (jump - 1));
            enSuelo = false;
        }
    }

    public boolean puedePatear() {
        return puedeMoverse() && ticksEnfriamiento == 0;
    }

    /** Inicia la animación/ventana de la patada. */
    public void iniciarPatada() {
        ticksPatada = TICKS_PATADA;
        ticksEnfriamiento = TICKS_ENFRIAMIENTO;
    }

    /** Patada que conecta con el rival: daño = 10 x multiplicadorKick. */
    public void patear(Jugador rival) {
        rival.recibirDano(DANO_PATADA * getMultiplicadorKick());
    }

    /** Con la barra llena activa el poder (aura); la barra se vacía y vuelve a cargar. */
    public void activarPoder() {
        boolean inconsciente = EFECTO_INCONSCIENTE.equals(efecto);
        if (barraPoder >= BARRA_MAXIMA && !poderActivo && ticksAturdido == 0 && !inconsciente) {
            poderActivo = true;
            barraPoder = 0;
        }
    }

    public void consumirPoder() {
        poderActivo = false;
    }

    public void recibirDano(double dano) {
        if (ticksAturdido > 0) {
            return;
        }
        vidaActual = Math.max(0, vidaActual - dano);
        if (vidaActual == 0) {
            ticksAturdido = SEGUNDOS_ATURDIMIENTO * Partido.TICKS_POR_SEGUNDO;
        }
    }

    /** El nuevo efecto reemplaza al anterior (los efectos no se acumulan). */
    public void aplicarEfecto(String nuevoEfecto, double segundos) {
        efecto = nuevoEfecto;
        ticksEfecto = (int) Math.round(segundos * Partido.TICKS_POR_SEGUNDO);
        if (EFECTO_INCONSCIENTE.equals(nuevoEfecto)) {
            velocidadY = -IMPULSO_INCONSCIENTE * escala;
            enSuelo = false;
        }
    }

    public void recibirGol() {
        barraPoder = Math.min(BARRA_MAXIMA, barraPoder + BARRA_MAXIMA / 4);
    }

    public void anotarGol() {
        goles++;
    }

    public void ganarPuntos(int cantidad) {
        puntos += cantidad;
    }

    // ------------------------------------------------------------ mejoras
    public long getCostoSiguienteMejora() {
        return COSTO_BASE_MEJORA << mejorasCompradas;
    }

    /** Sube un nivel la estadística si hay puntos y no está en el máximo. */
    public void mejorar(String estadistica) throws DOPOSoccerException {
        int nivel = getNivel(estadistica);
        if (nivel >= NIVEL_MAXIMO) {
            throw new DOPOSoccerException(DOPOSoccerException.VALOR_ESTADISTICA_INVALIDO,
                    estadistica + " ya está en el nivel máximo (" + NIVEL_MAXIMO + ").");
        }
        long costo = getCostoSiguienteMejora();
        if (puntos < costo) {
            throw new DOPOSoccerException(DOPOSoccerException.PUNTOS_INSUFICIENTES,
                    "Necesita " + costo + " puntos y tiene " + puntos + ".");
        }
        double vidaMaximaAntes = getVidaMaxima();
        puntos -= costo;
        mejorasCompradas++;
        switch (estadistica) {
            case SPEED: speed++; break;
            case JUMP: jump++; break;
            case KICK: kick++; break;
            default: survival++; break;
        }
        if (SURVIVAL.equals(estadistica)) {
            vidaActual += getVidaMaxima() - vidaMaximaAntes;
        }
    }

    public int getNivel(String estadistica) throws DOPOSoccerException {
        if (estadistica != null) {
            switch (estadistica) {
                case SPEED: return speed;
                case JUMP: return jump;
                case KICK: return kick;
                case SURVIVAL: return survival;
                default: break;
            }
        }
        throw new DOPOSoccerException(DOPOSoccerException.ESTADISTICA_INVALIDA, "Valor recibido: " + estadistica);
    }

    // ------------------------------------------------------------ estado
    public boolean isAturdido() { return ticksAturdido > 0; }

    public boolean puedeMoverse() {
        return ticksAturdido == 0 && !EFECTO_INCONSCIENTE.equals(efecto) && !EFECTO_EMPUJE.equals(efecto);
    }

    public boolean puedeSaltar() {
        return puedeMoverse() && !EFECTO_ELECTROCUTADO.equals(efecto);
    }

    public double getVidaMaxima() { return VIDA_BASE * (1 + 0.10 * (survival - 1)); }
    public double getMultiplicadorKick() { return 1 + 0.10 * (kick - 1); }

    public double getVelocidad() {
        double v = VELOCIDAD_BASE * escala * (1 + 0.10 * (speed - 1));
        return EFECTO_ELECTROCUTADO.equals(efecto) ? v * 0.5 : v;
    }

    public int getDireccionAtaque() { return numero == 1 ? 1 : -1; }

    public double getAltoTotal() { return (2 * RADIO_CABEZA + ALTO_PIES) * escala; }
    public double getCabezaX() { return x; }
    public double getCabezaY() { return y - (ALTO_PIES + RADIO_CABEZA) * escala; }
    public double getRadioCabeza() { return RADIO_CABEZA * escala; }

    /** Rectángulo de los pies {x0, y0, x1, y1}. */
    public double[] getZonaPies() {
        return new double[] {x - MEDIO_ANCHO_PIES * escala, y - ALTO_PIES * escala, x + MEDIO_ANCHO_PIES * escala, y};
    }

    /** Zona que alcanza el pie al patear (hacia donde mira el personaje). */
    public double[] getZonaPatada() {
        double pies = MEDIO_ANCHO_PIES * escala;
        double alcance = ALCANCE_PIE * escala;
        double x0 = miraA > 0 ? x - pies : x - pies - alcance;
        double x1 = miraA > 0 ? x + pies + alcance : x + pies;
        return new double[] {x0, y - 50 * escala, x1, y};
    }

    /** Rectángulo de todo el cuerpo (para saber si la patada alcanza al rival). */
    public double[] getZonaCuerpo() {
        return new double[] {x - RADIO_CABEZA * escala, y - getAltoTotal(), x + RADIO_CABEZA * escala, y};
    }

    /** Coloca al jugador (lo usan las pruebas y, en la versión dos, al abrir una partida). */
    public void setPosicion(double nuevoX, double nuevoY) {
        x = nuevoX;
        y = nuevoY;
    }

    public int getNumero() { return numero; }
    public Personaje getPersonaje() { return personaje; }
    public void setPersonaje(Personaje personaje) { this.personaje = personaje; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getVelocidadX() { return velocidadX; }
    public double getVelocidadY() { return velocidadY; }
    public int getMiraA() { return miraA; }
    public int getGoles() { return goles; }
    public double getVidaActual() { return vidaActual; }
    public double getBarraPoder() { return barraPoder; }
    public boolean isPoderActivo() { return poderActivo; }
    public String getEfecto() { return efecto; }
    public int getTicksPatada() { return ticksPatada; }
    public double getSegundosAturdido() { return ticksAturdido / (double) Partido.TICKS_POR_SEGUNDO; }
    public long getPuntos() { return puntos; }
    public boolean isEnSuelo() { return enSuelo; }
}
