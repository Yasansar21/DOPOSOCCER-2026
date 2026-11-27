package domain;

/**
 * Clase para manejar excepciones específicas del juego DOPOSoccer.
 * Todos los errores que el usuario puede provocar (datos inválidos, puntos
 * insuficientes, funciones de la versión dos, etc.) se reportan con ella.
 */
public class DOPOSoccerException extends Exception {
    private static final long serialVersionUID = 1L;

    public static final String PERSONAJE_NO_DISPONIBLE = "El personaje seleccionado no está disponible.";
    public static final String VALOR_ESTADISTICA_INVALIDO = "El valor de la estadística supera el límite permitido.";

    public static final String VALOR_INVALIDO = "El valor ingresado no es válido.";
    public static final String TIPO_INVALIDO = "El tipo de partido no es válido. Escoja \"Por tiempo\" o \"Por goles\".";
    public static final String RESOLUCION_INVALIDA = "La resolución de la cancha no es válida.";
    public static final String MODALIDAD_INVALIDA = "La modalidad de juego no es válida.";
    public static final String MODALIDAD_NO_DISPONIBLE = "La modalidad Jugador vs Máquina estará disponible en la versión dos.";
    public static final String ESTADISTICA_INVALIDA = "La estadística indicada no existe.";
    public static final String PUNTOS_INSUFICIENTES = "No tiene puntos suficientes para esta mejora.";
    public static final String FUNCION_NO_DISPONIBLE = "Esta función estará disponible en la versión dos.";

    public DOPOSoccerException(String message) {
        super(message);
    }

    /** Mensaje + detalle (se muestran en dos líneas, como en la maqueta del error). */
    public DOPOSoccerException(String message, String detalle) {
        super(message + "\n" + detalle);
    }

    public DOPOSoccerException(String message, Throwable causa) {
        super(message, causa);
    }
}
