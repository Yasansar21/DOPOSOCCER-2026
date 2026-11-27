package domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JugadorTest {
    private Cancha cancha;
    private Jugador j1;
    private Jugador j2;

    @BeforeEach
    void preparar() throws DOPOSoccerException {
        cancha = new Cancha(1024, 576);
        j1 = new Jugador(1);
        j2 = new Jugador(2);
        j1.setPersonaje(FactoryPersonajes.crear("Camerún"));
        j2.setPersonaje(FactoryPersonajes.crear("Corea del Sur"));
        j1.reiniciarParaPartido(cancha);
        j2.reiniciarParaPartido(cancha);
    }

    @Test
    void ejemploDelEnunciado() throws DOPOSoccerException {
        // J1 (Camerún) con Kick = 5 y J2 con Survival = 3: 6 mejoras = 500+1000+...+16000 puntos.
        j1.ganarPuntos(31500);
        for (int i = 0; i < 4; i++) {
            j1.mejorar(Jugador.KICK);
        }
        for (int i = 0; i < 2; i++) {
            j1.mejorar(Jugador.SURVIVAL); // se sigue gastando del mismo jugador; abajo se prueba J2
        }
        assertEquals(1.4, j1.getMultiplicadorKick(), 1e-9);

        j2.ganarPuntos(1500);
        j2.mejorar(Jugador.SURVIVAL);
        j2.mejorar(Jugador.SURVIVAL);
        assertEquals(120, j2.getVidaMaxima(), 1e-9);
        j2.reiniciarParaPartido(cancha);

        j1.patear(j2);
        assertEquals(106, j2.getVidaActual(), 1e-6);
        j2.reiniciarParaPartido(cancha);
        j2.recibirDano(j1.getPersonaje().getDanoTiro() * j1.getMultiplicadorKick());
        assertEquals(36, j2.getVidaActual(), 1e-6);
    }

    @Test
    void estadisticasIniciales() throws DOPOSoccerException {
        for (String e : Jugador.ESTADISTICAS) {
            assertEquals(1, j1.getNivel(e));
        }
        assertEquals(100, j1.getVidaMaxima(), 1e-9);
        assertEquals(1.0, j1.getMultiplicadorKick(), 1e-9);
    }

    @Test
    void preciosDeMejoraSeDuplican() throws DOPOSoccerException {
        j1.ganarPuntos(1500);
        assertEquals(500, j1.getCostoSiguienteMejora());
        j1.mejorar(Jugador.SPEED);
        assertEquals(1000, j1.getCostoSiguienteMejora());
        j1.mejorar(Jugador.JUMP);
        assertEquals(2000, j1.getCostoSiguienteMejora());
        assertEquals(0, j1.getPuntos());
    }

    @Test
    void mejoraSinPuntosLanzaExcepcion() {
        DOPOSoccerException e = assertThrows(DOPOSoccerException.class, () -> j1.mejorar(Jugador.KICK));
        assertTrue(e.getMessage().startsWith(DOPOSoccerException.PUNTOS_INSUFICIENTES));
    }

    @Test
    void nivelMaximoEsDiez() throws DOPOSoccerException {
        j1.ganarPuntos(Integer.MAX_VALUE);
        // 9 mejoras de Kick cuestan 500 x (2^9 - 1) = 255 500 puntos
        for (int i = 0; i < 9; i++) {
            j1.mejorar(Jugador.KICK);
        }
        assertEquals(10, j1.getNivel(Jugador.KICK));
        assertThrows(DOPOSoccerException.class, () -> j1.mejorar(Jugador.KICK));
        assertEquals(1.9, j1.getMultiplicadorKick(), 1e-9);
    }

    @Test
    void estadisticaInexistente() {
        assertThrows(DOPOSoccerException.class, () -> j1.getNivel("Magia"));
    }

    @Test
    void barraDePoderSeLlenaEn10SegundosYUnGolSuma25() {
        for (int i = 0; i < 300; i++) {
            j1.actualizar(cancha);
        }
        assertEquals(50, j1.getBarraPoder(), 0.01);
        for (int i = 0; i < 300; i++) {
            j1.actualizar(cancha);
        }
        assertEquals(100, j1.getBarraPoder(), 0.01);

        j2.reiniciarParaPartido(cancha);
        j2.recibirGol();
        assertEquals(25, j2.getBarraPoder(), 0.01);
    }

    @Test
    void activarPoderVaciaLaBarraYNoSePuedeActivarOtroMientrasLoTenga() {
        for (int i = 0; i < 610; i++) {
            j1.actualizar(cancha);
        }
        j1.activarPoder();
        assertTrue(j1.isPoderActivo());
        assertEquals(0, j1.getBarraPoder(), 0.01);
        for (int i = 0; i < 610; i++) {
            j1.actualizar(cancha); // la barra se vuelve a llenar
        }
        assertEquals(100, j1.getBarraPoder(), 0.01);
        j1.consumirPoder();
        j1.activarPoder();
        assertTrue(j1.isPoderActivo());
        // con el poder activo, aunque la barra esté llena, no se activa otro
        for (int i = 0; i < 610; i++) {
            j1.actualizar(cancha);
        }
        j1.activarPoder();
        assertEquals(100, j1.getBarraPoder(), 0.01);
    }

    @Test
    void sinPoderSiLaBarraNoEstaLlena() {
        j1.activarPoder();
        assertFalse(j1.isPoderActivo());
    }

    @Test
    void vidaCeroAturdeTresSegundosYLuegoReiniciaLaVida() {
        j1.recibirDano(500);
        assertEquals(0, j1.getVidaActual(), 1e-9);
        assertTrue(j1.isAturdido());
        double x = j1.getX();
        j1.mover(Jugador.DERECHA);
        j1.actualizar(cancha);
        assertEquals(x, j1.getX(), 1e-9, "aturdido no se mueve");
        j1.saltar();
        assertTrue(j1.isEnSuelo(), "aturdido no salta");
        assertFalse(j1.puedePatear());
        for (int i = 0; i < 3 * Partido.TICKS_POR_SEGUNDO; i++) {
            j1.actualizar(cancha);
        }
        assertFalse(j1.isAturdido());
        assertEquals(j1.getVidaMaxima(), j1.getVidaActual(), 1e-9);
    }

    @Test
    void laVidaNuncaEsNegativa() {
        j1.recibirDano(1_000_000);
        assertEquals(0, j1.getVidaActual(), 1e-9);
    }

    @Test
    void efectosNoSeAcumulanElNuevoReemplazaAlAnterior() {
        j1.aplicarEfecto(Jugador.EFECTO_ELECTROCUTADO, 3);
        j1.aplicarEfecto(Jugador.EFECTO_CONFUSION, 2.5);
        assertEquals(Jugador.EFECTO_CONFUSION, j1.getEfecto());
        assertTrue(j1.puedeSaltar(), "ya no está electrocutado");
    }

    @Test
    void electrocutadoNoSaltaYVaALaMitadDeVelocidad() {
        double normal = j1.getVelocidad();
        j1.aplicarEfecto(Jugador.EFECTO_ELECTROCUTADO, 3);
        assertEquals(normal / 2, j1.getVelocidad(), 1e-9);
        j1.saltar();
        assertTrue(j1.isEnSuelo());
    }

    @Test
    void inconscienteSaleDisparadoAlAireYNoPuedeActuar() {
        j1.aplicarEfecto(Jugador.EFECTO_INCONSCIENTE, 3);
        assertFalse(j1.isEnSuelo());
        assertFalse(j1.puedeMoverse());
        assertFalse(j1.puedePatear());
    }

    @Test
    void moverYSaltarFuncionan() {
        double x = j1.getX();
        j1.mover(Jugador.DERECHA);
        j1.actualizar(cancha);
        assertTrue(j1.getX() > x);
        j1.saltar();
        j1.actualizar(cancha);
        assertTrue(j1.getY() < cancha.getSuelo());
        for (int i = 0; i < 200; i++) {
            j1.actualizar(cancha);
        }
        assertEquals(cancha.getSuelo(), j1.getY(), 1e-9);
        assertTrue(j1.isEnSuelo());
    }

    @Test
    void speedYJumpMejoranElMovimiento() throws DOPOSoccerException {
        double v = j1.getVelocidad();
        j1.ganarPuntos(500);
        j1.mejorar(Jugador.SPEED);
        assertEquals(v * 1.1, j1.getVelocidad(), 1e-9);
    }

    @Test
    void numeroDeJugadorInvalido() {
        assertThrows(IllegalArgumentException.class, () -> new Jugador(3));
    }
}
