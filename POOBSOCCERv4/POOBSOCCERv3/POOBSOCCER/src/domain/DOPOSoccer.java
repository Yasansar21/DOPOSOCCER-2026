package domain;

import java.util.List;
import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;

/**
 * Clase principal de la capa de dominio (Fachada). La capa de presentación solo
 * habla con esta clase. Mantiene a los dos jugadores entre partidos para
 * conservar sus puntos y estadísticas.
 */
public class DOPOSoccer implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final String JUGADOR_VS_JUGADOR = "Jugador vs Jugador";
    public static final String JUGADOR_VS_MAQUINA = "Jugador vs Máquina";
    public static final String[] MODALIDADES = {JUGADOR_VS_JUGADOR, JUGADOR_VS_MAQUINA};
    public static final String[] PERFILES_MAQUINA = {"Torpe", "Ofensiva", "Defensiva", "Experta"};
    public static final String POR_TIEMPO = "Por tiempo";
    public static final String POR_GOLES = "Por goles";
    public static final String[] TIPOS_PARTIDO = {POR_TIEMPO, POR_GOLES};

    private Jugador jugador1 = new Jugador(1);
    private Jugador jugador2 = new Jugador(2);
    private Partido partidoActual;
    private boolean maquinaActiva;
    private String perfilMaquina = PERFILES_MAQUINA[0];
    private Maquina maquinaActual;

    public DOPOSoccer() {
    }

    /**
     * Valida la configuración de la ventana principal y crea el partido.
     * @param valor texto del campo "Minutos del partido" o "Goles para ganar"
     */
    public Partido configurarPartido(String modalidad, String perfilMaquina, String pais1, String pais2,
                                     String tipo, String valor, String resolucion) throws DOPOSoccerException {
        if (!JUGADOR_VS_JUGADOR.equals(modalidad) && !JUGADOR_VS_MAQUINA.equals(modalidad)) {
            throw new DOPOSoccerException(DOPOSoccerException.MODALIDAD_INVALIDA, "Valor recibido: " + modalidad);
        }
        String tipoInterno;
        String campo;
        int maximo;
        if (POR_TIEMPO.equals(tipo)) {
            tipoInterno = Partido.TIEMPO;
            campo = "Minutos del partido";
            maximo = Partido.MAX_MINUTOS;
        } else if (POR_GOLES.equals(tipo)) {
            tipoInterno = Partido.GOLES;
            campo = "Goles para ganar";
            maximo = Partido.MAX_GOLES;
        } else {
            throw new DOPOSoccerException(DOPOSoccerException.TIPO_INVALIDO, "Valor recibido: " + tipo);
        }
        int limite = leerLimite(valor, campo, maximo);
        Cancha cancha = Cancha.desdeResolucion(resolucion);
        Personaje p1 = FactoryPersonajes.crear(pais1);
        Personaje p2 = FactoryPersonajes.crear(pais2);
        jugador1.setPersonaje(p1);
        jugador2.setPersonaje(p2);
        partidoActual = new Partido(jugador1, jugador2, cancha, tipoInterno, limite);
        maquinaActiva = JUGADOR_VS_MAQUINA.equals(modalidad);
        this.perfilMaquina = perfilValido(perfilMaquina) ? perfilMaquina : PERFILES_MAQUINA[0];
        maquinaActual = maquinaActiva ? new Maquina(this.perfilMaquina) : null;
        return partidoActual;
    }

    private int leerLimite(String valor, String campo, int maximo) throws DOPOSoccerException {
        String recibido = valor == null ? "" : valor.trim();
        try {
            int n = Integer.parseInt(recibido);
            if (n > 0 && n <= maximo) {
                return n;
            }
        } catch (NumberFormatException e) {
            // se reporta abajo con el mismo mensaje
        }
        throw new DOPOSoccerException(DOPOSoccerException.VALOR_INVALIDO,
                "Escriba un número entero entre 1 y " + maximo + " en el campo \"" + campo
                        + "\" valor recibido: " + recibido);
    }

    public void mejorarEstadistica(int numeroJugador, String estadistica) throws DOPOSoccerException {
        getJugador(numeroJugador).mejorar(estadistica);
    }

    public Jugador getJugador(int numero) {
        if (numero == 1) {
            return jugador1;
        }
        if (numero == 2) {
            return jugador2;
        }
        throw new IllegalArgumentException("Jugador inexistente: " + numero);
    }

    public Partido getPartidoActual() { return partidoActual; }
    public boolean isMaquinaActiva() { return maquinaActiva; }
    public String getPerfilMaquina() { return perfilMaquina; }
    public Maquina getMaquinaActual() { return maquinaActual; }
    public List<String> getPersonajes() { return FactoryPersonajes.nombres(); }
    public String[] getResoluciones() { return Cancha.RESOLUCIONES; }

    public void guardarPartida(String ruta) throws DOPOSoccerException {
        if (partidoActual == null || partidoActual.isFinalizado()) {
            throw new DOPOSoccerException(DOPOSoccerException.VALOR_INVALIDO,
                    "No hay un partido activo para guardar.");
        }
        if (ruta == null || ruta.trim().isEmpty()) {
            throw new DOPOSoccerException(DOPOSoccerException.VALOR_INVALIDO,
                    "Seleccione dónde guardar la partida.");
        }
        Path temporal = null;
        try {
            Path destino = Path.of(ruta).toAbsolutePath();
            if (Files.isDirectory(destino)) {
                throw new IOException("Seleccione un archivo, no una carpeta.");
            }
            // Solo se reemplaza el archivo anterior cuando termina la escritura.
            temporal = Files.createTempFile(destino.getParent(), "dopo-", ".tmp");
            try (ObjectOutputStream salida = new ObjectOutputStream(Files.newOutputStream(temporal))) {
                salida.writeObject(this);
            }
            try {
                Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | InvalidPathException | SecurityException e) {
            throw new DOPOSoccerException("No se pudo guardar la partida.\n" + e.getMessage(), e);
        } finally {
            if (temporal != null) {
                try {
                    Files.deleteIfExists(temporal);
                } catch (IOException | SecurityException e) {
                    DOPOSoccerLog.registrar("No se pudo borrar el archivo temporal de la partida", e);
                }
            }
        }
    }

    public void cargarPartida(String ruta) throws DOPOSoccerException {
        if (ruta == null || ruta.isBlank()) {
            throw new DOPOSoccerException("No se pudo abrir la partida.", "Seleccione un archivo .dopo.");
        }
        DOPOSoccer guardado;
        try (ObjectInputStream entrada = new ObjectInputStream(Files.newInputStream(Path.of(ruta)))) {
            entrada.setObjectInputFilter(DOPOSoccer::filtrarPartida);
            if (!(entrada.readObject() instanceof DOPOSoccer partidaGuardada) || !partidaGuardada.esPartidaGuardada()) {
                throw new InvalidObjectException("El archivo no contiene un partido activo válido.");
            }
            guardado = partidaGuardada;
        } catch (NoSuchFileException e) {
            throw new DOPOSoccerException("No se pudo abrir la partida.\nEl archivo seleccionado no existe.", e);
        } catch (IOException | ClassNotFoundException | InvalidPathException | SecurityException e) {
            throw new DOPOSoccerException("No se pudo abrir la partida.\nEl archivo no se puede leer "
                    + "o no corresponde a una partida compatible de DOPOsoccer.", e);
        }
        // Las referencias del partido, del balón y de la fachada comparten los jugadores recuperados.
        jugador1 = guardado.jugador1;
        jugador2 = guardado.jugador2;
        maquinaActiva = guardado.maquinaActiva;
        perfilMaquina = guardado.perfilMaquina;
        maquinaActual = guardado.maquinaActual;
        partidoActual = guardado.partidoActual;
        partidoActual.reanudar();
    }

    private boolean esPartidaGuardada() {
        return partidoActual != null && !partidoActual.isFinalizado()
                && jugador1 != null && jugador1.getNumero() == 1 && jugador1.getPersonaje() != null
                && jugador2 != null && jugador2.getNumero() == 2 && jugador2.getPersonaje() != null
                && partidoActual.getJugador1() == jugador1 && partidoActual.getJugador2() == jugador2
                && partidoActual.getCancha() != null && partidoActual.getBalon() != null
                && maquinaActiva == (maquinaActual != null) && perfilValido(perfilMaquina);
    }

    private static ObjectInputFilter.Status filtrarPartida(ObjectInputFilter.FilterInfo info) {
        if (info.depth() > 20 || info.references() > 256 || info.arrayLength() > 64) {
            return ObjectInputFilter.Status.REJECTED;
        }
        Class<?> tipo = info.serialClass();
        if (tipo == null) {
            return ObjectInputFilter.Status.UNDECIDED;
        }
        if (tipo == DOPOSoccer.class || tipo == Partido.class || tipo == Jugador.class
                || tipo == Balon.class || tipo == Cancha.class || tipo == Maquina.class
                || tipo == ArrayList.class || tipo == Object[].class || tipo == String.class
                || Personaje.class.isAssignableFrom(tipo)) {
            return ObjectInputFilter.Status.ALLOWED;
        }
        return ObjectInputFilter.Status.REJECTED;
    }

    private boolean perfilValido(String perfil) {
        for (String opcion : PERFILES_MAQUINA) {
            if (opcion.equals(perfil)) return true;
        }
        return false;
    }
}
