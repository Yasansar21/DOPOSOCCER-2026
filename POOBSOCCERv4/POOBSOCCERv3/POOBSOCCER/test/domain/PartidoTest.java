package domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PartidoTest {
    private DOPOSoccer juego;

    @BeforeEach
    void preparar() {
        juego = new DOPOSoccer();
    }

    private Partido crear(String personaje1, String personaje2, String tipo, String valor) throws DOPOSoccerException {
        return juego.configurarPartido(DOPOSoccer.JUGADOR_VS_JUGADOR, "Torpe", personaje1, personaje2, tipo, valor,
                "1024 x 576");
    }

    private void avanzar(Partido p, int ticks) {
        for (int i = 0; i < ticks; i++) {
            p.actualizarEstado();
        }
    }

    /** Mete el balón en el arco que defiende el jugador indicado (anota el rival). */
    private void golContra(Partido p, int jugadorQueRecibe) {
        Cancha c = p.getCancha();
        double x = jugadorQueRecibe == 1 ? 12 : c.getAncho() - 12;
        p.getBalon().setPosicion(x, c.getSuelo() - 20);
        p.getBalon().setVelocidad(jugadorQueRecibe == 1 ? -3 : 3, 0);
        p.actualizarEstado();
    }

    @Test
    void marcadorYEstadoInicial() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "1");
        assertEquals(0, p.getJugador1().getGoles());
        assertEquals(0, p.getJugador2().getGoles());
        assertEquals(0, p.getJugador1().getBarraPoder(), 1e-9);
        assertEquals(100, p.getJugador1().getVidaActual(), 1e-9);
        assertEquals(60, p.getSegundosRestantes());
        assertFalse(p.isFinalizado());
    }

    @Test
    void elTiempoAvanzaYSePuedePausar() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "1");
        avanzar(p, 120);
        assertEquals(58, p.getSegundosRestantes());
        p.pausar();
        avanzar(p, 600);
        assertEquals(58, p.getSegundosRestantes());
        p.reanudar();
        avanzar(p, 60);
        assertEquals(57, p.getSegundosRestantes());
    }

    @Test
    void enPausaNoSeMuevenLosJugadores() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "1");
        double x = p.getJugador1().getX();
        p.pausar();
        p.mover(1, Jugador.DERECHA);
        p.actualizarEstado();
        assertEquals(x, p.getJugador1().getX(), 1e-9);
    }

    @Test
    void golAnotadoSumaMarcadorYReiniciaPosiciones() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_GOLES, "3");
        p.mover(1, Jugador.DERECHA);
        avanzar(p, 10);
        golContra(p, 1);
        assertEquals(0, p.getJugador1().getGoles());
        assertEquals(1, p.getJugador2().getGoles());
        assertTrue(p.getJugador1().getBarraPoder() >= 25 && p.getJugador1().getBarraPoder() < 30,
                "quien recibe el gol gana un cuarto de barra de inmediato");
        assertEquals(p.getCancha().getAncho() * 0.25, p.getJugador1().getX(), 1e-9);
        assertEquals(p.getCancha().getAncho() / 2.0, p.getBalon().getX(), 1e-9, "el balón cae del centro");
        assertTrue(p.getTicksGol() > 0);
    }

    @Test
    void porGolesGanaElPrimeroEnLlegar() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_GOLES, "2");
        golContra(p, 2); // anota J1
        assertFalse(p.isFinalizado());
        golContra(p, 2);
        assertTrue(p.isFinalizado());
        assertSame(p.getJugador1(), p.getGanador());
        assertEquals(100, p.getPuntosObtenidos1());
        assertEquals(25, p.getPuntosObtenidos2());
        assertEquals(100, p.getJugador1().getPuntos());
        assertEquals(25, p.getJugador2().getPuntos());
    }

    @Test
    void porTiempoGanaQuienTengaMasGoles() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "1");
        golContra(p, 1); // anota J2
        avanzar(p, 60 * 60 + 5);
        assertTrue(p.isFinalizado());
        assertSame(p.getJugador2(), p.getGanador());
    }

    @Test
    void empateVaAMuerteSubitaYGanaElPrimerGol() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "1");
        avanzar(p, 60 * 60 + 5);
        assertFalse(p.isFinalizado());
        assertTrue(p.isMuerteSubita());
        golContra(p, 2);
        assertTrue(p.isFinalizado());
        assertSame(p.getJugador1(), p.getGanador());
    }

    @Test
    void terminarEnCualquierMomento() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "5");
        golContra(p, 2);
        p.terminar();
        assertTrue(p.isFinalizado());
        assertSame(p.getJugador1(), p.getGanador());
        p.terminar(); // no vuelve a dar puntos
        assertEquals(100, p.getJugador1().getPuntos());
    }

    @Test
    void terminarEmpatadoNoTieneGanador() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "5");
        p.terminar();
        assertNull(p.getGanador());
        assertEquals(25, p.getPuntosObtenidos1());
        assertEquals(25, p.getPuntosObtenidos2());
    }

    @Test
    void elProgresoSeConservaEntrePartidos() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_GOLES, "1");
        golContra(p, 2);
        assertEquals(100, juego.getJugador(1).getPuntos());
        Partido p2 = crear("Nigeria", "Estados Unidos", DOPOSoccer.POR_GOLES, "1");
        assertEquals(100, p2.getJugador1().getPuntos());
        assertEquals("Nigeria", p2.getJugador1().getPersonaje().getPais());
    }

    @Test
    void patadaALaBarraDelRivalHaceDanoYNoSiTocaElBalon() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "5");
        Cancha c = p.getCancha();
        p.getJugador1().setPosicion(300, c.getSuelo());
        p.getJugador2().setPosicion(380, c.getSuelo());
        p.patear(1);
        assertEquals(90, p.getJugador2().getVidaActual(), 1e-6);
    }

    @Test
    void patearElBalonSoloLoImpulsaSinHacerDano() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "5");
        Cancha c = p.getCancha();
        p.getJugador1().setPosicion(300, c.getSuelo());
        p.getJugador2().setPosicion(380, c.getSuelo());
        p.getBalon().setPosicion(350, c.getSuelo() - 20);
        p.getBalon().setVelocidad(0, 0);
        p.patear(1);
        assertEquals(100, p.getJugador2().getVidaActual(), 1e-6);
        assertTrue(p.getBalon().getVelocidadX() > 0);
    }

    @Test
    void tiroDePoderDeCoreaGolpeaYEmpujaAlRival() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "5");
        Cancha c = p.getCancha();
        Jugador j1 = p.getJugador1();
        Jugador j2 = p.getJugador2();
        avanzar(p, 600); // la barra se llena en 10 s
        p.activarPoder(1);
        assertTrue(j1.isPoderActivo());
        // el balón toca al personaje con el poder: se ejecuta el tiro y desaparece el aura
        p.getBalon().setPosicion(j1.getX() + 45, j1.getCabezaY());
        p.getBalon().setVelocidad(0, 0);
        p.actualizarEstado();
        assertFalse(j1.isPoderActivo());
        assertTrue(p.getBalon().isTiroPoder());
        avanzar(p, 60);
        assertEquals(60, j2.getVidaActual(), 1e-6, "40 de daño x multiplicador 1.0");
        assertEquals(Jugador.EFECTO_EMPUJE, j2.getEfecto());
        assertTrue(j2.getX() > c.getAncho() * 0.75, "es lanzado hacia su propio arco");
    }

    @Test
    void golConTiroDePoderSinTocarAlRivalCuentaPeroNoHaceDanoNiEfecto() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "5");
        Cancha c = p.getCancha();
        Jugador j1 = p.getJugador1();
        Jugador j2 = p.getJugador2();
        avanzar(p, 600);
        p.activarPoder(1);
        p.getBalon().setPosicion(j1.getX() + 45, j1.getCabezaY());
        p.getBalon().setVelocidad(0, 0);
        p.actualizarEstado();
        assertTrue(p.getBalon().isTiroPoder());
        j2.setPosicion(100, c.getSuelo()); // el rival no está en la trayectoria
        avanzar(p, 45);
        assertEquals(1, j1.getGoles(), "el gol cuenta");
        assertEquals(100, j2.getVidaActual(), 1e-6, "pero no hay daño");
        assertNull(j2.getEfecto(), "ni efecto");
    }

    @Test
    void ilusionGeneraOchoBalonesYLosFalsosDesaparecen() throws DOPOSoccerException {
        Partido p = crear("Estados Unidos", "Nigeria", DOPOSoccer.POR_TIEMPO, "5");
        Jugador j1 = p.getJugador1();
        avanzar(p, 600);
        p.activarPoder(1);
        p.getBalon().setPosicion(j1.getX() + 45, j1.getCabezaY());
        p.getBalon().setVelocidad(0, 0);
        p.actualizarEstado();
        assertEquals(7, p.getBalonesFalsos().size());
        avanzar(p, 3 * 60);
        assertTrue(p.getBalonesFalsos().isEmpty(), "los falsos desaparecen al terminar el efecto");
    }

    @Test
    void elBalonFalsoNuncaCuentaComoGol() throws DOPOSoccerException {
        Partido p = crear("Estados Unidos", "Nigeria", DOPOSoccer.POR_TIEMPO, "5");
        Jugador j1 = p.getJugador1();
        avanzar(p, 600);
        p.activarPoder(1);
        p.getBalon().setPosicion(j1.getX() + 45, j1.getCabezaY());
        p.getBalon().setVelocidad(0, 0);
        p.actualizarEstado();
        Balon falso = p.getBalonesFalsos().get(0);
        // un balón real sobre el balón falso: lo dejamos lejos y metemos solo el falso al arco
        p.getBalon().setPosicion(p.getCancha().getAncho() / 2.0, 50);
        p.getBalon().setVelocidad(0, 0);
        falso.setPosicion(12, p.getCancha().getSuelo() - 20);
        falso.setVelocidad(-3, 0);
        p.actualizarEstado();
        assertEquals(0, p.getJugador1().getGoles());
        assertEquals(0, p.getJugador2().getGoles());
    }

    @Test
    void elBalonRebotaEnElSuelo() throws DOPOSoccerException {
        Partido p = crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "5");
        Balon b = p.getBalon();
        double yInicial = b.getY();
        avanzar(p, 30);
        assertTrue(b.getY() > yInicial, "cae por la gravedad");
        boolean rebote = false;
        double ultimaVy = b.getVelocidadY();
        for (int i = 0; i < 200 && !rebote; i++) {
            p.actualizarEstado();
            if (ultimaVy > 0 && b.getVelocidadY() < 0) {
                rebote = true;
            }
            ultimaVy = b.getVelocidadY();
        }
        assertTrue(rebote);
        assertTrue(b.getY() + b.getRadio() <= p.getCancha().getSuelo() + 1e-6);
    }

    // ------------------------------------------------------------ validaciones
    @Test
    void minutosInvalidosUsanElMensajeDeLaMaqueta() {
        DOPOSoccerException e = assertThrows(DOPOSoccerException.class,
                () -> crear("Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "abc"));
        assertTrue(e.getMessage().startsWith(DOPOSoccerException.VALOR_INVALIDO + "\n"));
        assertTrue(e.getMessage().contains("\"Minutos del partido\""));
        assertTrue(e.getMessage().contains("valor recibido: abc"));
    }

    @Test
    void golesInvalidos() {
        assertThrows(DOPOSoccerException.class, () -> crear("Corea del Sur", "Camerún", DOPOSoccer.POR_GOLES, "0"));
        assertThrows(DOPOSoccerException.class, () -> crear("Corea del Sur", "Camerún", DOPOSoccer.POR_GOLES, "-3"));
        assertThrows(DOPOSoccerException.class, () -> crear("Corea del Sur", "Camerún", DOPOSoccer.POR_GOLES, ""));
        assertThrows(DOPOSoccerException.class, () -> crear("Corea del Sur", "Camerún", DOPOSoccer.POR_GOLES, "1000"));
    }

    @Test
    void personajeResolucionYTipoInvalidos() {
        assertThrows(DOPOSoccerException.class, () -> crear("Narnia", "Camerún", DOPOSoccer.POR_TIEMPO, "1"));
        assertThrows(DOPOSoccerException.class, () -> crear("Corea del Sur", "Camerún", "Por penales", "1"));
        assertThrows(DOPOSoccerException.class, () -> juego.configurarPartido(DOPOSoccer.JUGADOR_VS_JUGADOR, "Torpe",
                "Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "1", "10 x 10"));
    }

    @Test
    void jugadorVsMaquinaCreaElControlDelJugadorDos() throws DOPOSoccerException {
        Partido p = juego.configurarPartido(
                DOPOSoccer.JUGADOR_VS_MAQUINA, "Torpe", "Corea del Sur", "Camerún", DOPOSoccer.POR_TIEMPO, "1",
                "1024 x 576");
        assertTrue(juego.isMaquinaActiva());
        assertNotNull(juego.getMaquinaActual());
        assertEquals("Torpe", juego.getPerfilMaquina());
        assertEquals("Camerún", p.getJugador2().getPersonaje().getPais());
    }

    @Test
    void lasTresResolucionesSeConstruyen() throws DOPOSoccerException {
        for (String r : Cancha.RESOLUCIONES) {
            Cancha c = Cancha.desdeResolucion(r);
            assertEquals(Integer.parseInt(r.split(" x ")[0]), c.getAncho());
            assertTrue(c.getSuelo() < c.getAlto());
        }
    }

    @Test
    void sePuedenAgregarPersonajesNuevos() throws DOPOSoccerException {
        FactoryPersonajes.registrar("Colombia", Nigeria::new);
        assertTrue(FactoryPersonajes.nombres().contains("Colombia"));
        assertNotNull(FactoryPersonajes.crear("Colombia"));
    }

    @Test
    void danosDeLosPoderesSegunElAnexo() throws DOPOSoccerException {
        assertEquals(40, FactoryPersonajes.crear("Corea del Sur").getDanoTiro(), 1e-9);
        assertEquals(60, FactoryPersonajes.crear("Camerún").getDanoTiro(), 1e-9);
        assertEquals(40, FactoryPersonajes.crear("Nigeria").getDanoTiro(), 1e-9);
        assertEquals(30, FactoryPersonajes.crear("Estados Unidos").getDanoTiro(), 1e-9);
    }
}
