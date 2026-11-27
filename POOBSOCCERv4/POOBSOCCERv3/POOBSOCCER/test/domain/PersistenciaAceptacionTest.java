package domain;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PersistenciaAceptacionTest {
    @TempDir
    Path carpeta;

    @Test
    void reabreUnPartidoPorTiempoConMarcadorCanchaYProgreso() throws Exception {
        DOPOSoccer juego = new DOPOSoccer();
        Partido original = crear(juego, DOPOSoccer.JUGADOR_VS_JUGADOR, "Torpe", DOPOSoccer.POR_TIEMPO);
        Jugador j1 = original.getJugador1();
        Jugador j2 = original.getJugador2();
        j1.ganarPuntos(700);
        juego.mejorarEstadistica(1, Jugador.SPEED);
        marcarParaJugadorUno(original);
        for (int i = 1; i < 120; i++) {
            original.actualizarEstado();
        }
        j2.recibirDano(20);
        j2.aplicarEfecto(Jugador.EFECTO_ELECTROCUTADO, 3);
        original.saltar(1);
        original.actualizarEstado();
        original.pausar();
        Path archivo = carpeta.resolve("partida por tiempo.dopo");
        juego.guardarPartida(archivo.toString());
        assertTrue(original.isPausado());

        DOPOSoccer recuperado = new DOPOSoccer();
        recuperado.cargarPartida(archivo.toString());
        Partido abierto = recuperado.getPartidoActual();
        assertAll(
                () -> assertFalse(recuperado.isMaquinaActiva()),
                () -> assertFalse(abierto.isPausado()),
                () -> assertEquals(Partido.TIEMPO, abierto.getTipoPartido()),
                () -> assertEquals(2, abierto.getLimite()),
                () -> assertEquals(1280, abierto.getCancha().getAncho()),
                () -> assertEquals(720, abierto.getCancha().getAlto()),
                () -> assertEquals(118, abierto.getSegundosRestantes()),
                () -> assertEquals(1, abierto.getJugador1().getGoles()),
                () -> assertEquals(0, abierto.getJugador2().getGoles()),
                () -> assertSame(abierto.getJugador1(), recuperado.getJugador(1)),
                () -> assertSame(abierto.getJugador2(), recuperado.getJugador(2)),
                () -> assertEquals("Estados Unidos", abierto.getJugador1().getPersonaje().getPais()),
                () -> assertEquals("Nigeria", abierto.getJugador2().getPersonaje().getPais()),
                () -> assertEquals(j1.getY(), abierto.getJugador1().getY()),
                () -> assertEquals(j1.getVelocidadY(), abierto.getJugador1().getVelocidadY()),
                () -> assertEquals(80, abierto.getJugador2().getVidaActual()),
                () -> assertEquals(Jugador.EFECTO_ELECTROCUTADO, abierto.getJugador2().getEfecto()),
                () -> assertEquals(j2.getBarraPoder(), abierto.getJugador2().getBarraPoder()),
                () -> assertEquals(200, recuperado.getJugador(1).getPuntos()),
                () -> assertEquals(2, recuperado.getJugador(1).getNivel(Jugador.SPEED)));
        for (int i = 0; i < Partido.TICKS_POR_SEGUNDO; i++) {
            abierto.actualizarEstado();
        }
        assertEquals(117, abierto.getSegundosRestantes());
    }

    @Test
    void reanudaElPerfilYLaCadenciaDeLaMaquinaYPermiteTerminarPorGoles() throws Exception {
        DOPOSoccer juego = new DOPOSoccer();
        Partido original = crear(juego, DOPOSoccer.JUGADOR_VS_MAQUINA, "Defensiva", DOPOSoccer.POR_GOLES);
        marcarParaJugadorUno(original);
        for (int i = 0; i < 2; i++) {
            juego.getMaquinaActual().actuar(original);
            original.actualizarEstado();
        }
        double posicionMaquina = original.getJugador2().getX();
        Path archivo = carpeta.resolve("maquina.dopo");
        juego.guardarPartida(archivo.toString());

        DOPOSoccer recuperado = new DOPOSoccer();
        recuperado.cargarPartida(archivo.toString());
        Partido abierto = recuperado.getPartidoActual();
        assertTrue(recuperado.isMaquinaActiva());
        assertEquals("Defensiva", recuperado.getPerfilMaquina());
        assertEquals(Partido.GOLES, abierto.getTipoPartido());
        assertEquals(2, abierto.getLimite());
        assertEquals(1, abierto.getJugador1().getGoles());
        recuperado.getMaquinaActual().actuar(abierto);
        abierto.actualizarEstado();
        assertTrue(abierto.getJugador2().getX() < posicionMaquina);

        marcarParaJugadorUno(abierto);
        assertTrue(abierto.isFinalizado());
        assertSame(recuperado.getJugador(1), abierto.getGanador());
        assertEquals(100, recuperado.getJugador(1).getPuntos());
        crear(recuperado, DOPOSoccer.JUGADOR_VS_JUGADOR, "Torpe", DOPOSoccer.POR_GOLES);
        assertEquals(100, recuperado.getJugador(1).getPuntos());
        assertNull(recuperado.getMaquinaActual());
    }

    @Test
    void conservaElTiroDePoderYLosBalonesFalsos() throws Exception {
        DOPOSoccer juego = new DOPOSoccer();
        Partido original = crear(juego, DOPOSoccer.JUGADOR_VS_JUGADOR, "Torpe", DOPOSoccer.POR_TIEMPO);
        for (int i = 0; i < 600; i++) {
            original.actualizarEstado();
        }
        original.activarPoder(1);
        Jugador atacante = original.getJugador1();
        original.getBalon().setPosicion(atacante.getX() + 52, atacante.getCabezaY());
        original.getBalon().setVelocidad(0, 0);
        original.actualizarEstado();
        assertEquals(7, original.getBalonesFalsos().size());
        Path archivo = carpeta.resolve("ilusion.dopo");
        juego.guardarPartida(archivo.toString());

        juego.cargarPartida(archivo.toString());
        Partido abierto = juego.getPartidoActual();
        assertTrue(abierto.getBalon().isTiroPoder());
        assertSame(abierto.getJugador1(), abierto.getBalon().getDueno());
        assertEquals(original.getBalon().getVelocidadX(), abierto.getBalon().getVelocidadX());
        assertEquals(7, abierto.getBalonesFalsos().size());
        assertEquals(original.getBalonesFalsos().get(0).getTicksVida(), abierto.getBalonesFalsos().get(0).getTicksVida());
        for (int i = 0; i < 180; i++) {
            abierto.actualizarEstado();
        }
        assertTrue(abierto.getBalonesFalsos().isEmpty());
    }

    @Test
    void rechazaArchivosInvalidosSinCambiarLaPartidaActual() throws Exception {
        DOPOSoccer juego = new DOPOSoccer();
        Partido original = crear(juego, DOPOSoccer.JUGADOR_VS_MAQUINA, "Experta", DOPOSoccer.POR_GOLES);
        Maquina maquina = juego.getMaquinaActual();
        Path faltante = carpeta.resolve("inexistente.dopo");
        Path texto = Files.writeString(carpeta.resolve("texto.dopo"), "archivo de texto");
        Path sinPartido = carpeta.resolve("sin-partido.dopo");
        try (ObjectOutputStream salida = new ObjectOutputStream(Files.newOutputStream(sinPartido))) {
            salida.writeObject(new DOPOSoccer());
        }
        for (Path ruta : new Path[]{faltante, texto, sinPartido}) {
            DOPOSoccerException error = assertThrows(DOPOSoccerException.class,
                    () -> juego.cargarPartida(ruta.toString()));
            assertTrue(error.getMessage().startsWith("No se pudo abrir la partida."));
            assertSame(original, juego.getPartidoActual());
            assertSame(maquina, juego.getMaquinaActual());
        }
        assertThrows(DOPOSoccerException.class, () -> juego.cargarPartida(null));
    }

    @Test
    void soloGuardaPartidasActivasYPermiteReemplazarUnGuardado() throws Exception {
        DOPOSoccer juego = new DOPOSoccer();
        Path archivo = carpeta.resolve("partida.dopo");
        assertThrows(DOPOSoccerException.class, () -> juego.guardarPartida(archivo.toString()));
        Partido partido = crear(juego, DOPOSoccer.JUGADOR_VS_JUGADOR, "Torpe", DOPOSoccer.POR_GOLES);
        juego.guardarPartida(archivo.toString());
        marcarParaJugadorUno(partido);
        juego.guardarPartida(archivo.toString());
        assertThrows(DOPOSoccerException.class, () -> juego.guardarPartida(carpeta.toString()));
        assertFalse(partido.isPausado());
        partido.terminar();
        assertThrows(DOPOSoccerException.class, () -> juego.guardarPartida(archivo.toString()));
        juego.cargarPartida(archivo.toString());
        assertEquals(1, juego.getPartidoActual().getJugador1().getGoles());
        assertFalse(juego.getPartidoActual().isFinalizado());
    }

    private Partido crear(DOPOSoccer juego, String modalidad, String perfil, String tipo) throws DOPOSoccerException {
        return juego.configurarPartido(modalidad, perfil, "Estados Unidos", "Nigeria", tipo, "2", "1280 x 720");
    }

    private void marcarParaJugadorUno(Partido partido) {
        Cancha cancha = partido.getCancha();
        partido.getBalon().setPosicion(cancha.getAncho() - 12, cancha.getSuelo() - 20);
        partido.getBalon().setVelocidad(3, 0);
        partido.actualizarEstado();
    }
}
