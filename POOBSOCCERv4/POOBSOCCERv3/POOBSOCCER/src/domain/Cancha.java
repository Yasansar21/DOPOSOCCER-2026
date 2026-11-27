package domain;

/**
 * Dimensiones de la cancha. Todo se calcula a partir del ancho elegido (16:9);
 * la escala permite que la física sea idéntica en las tres resoluciones.
 */
public class Cancha implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    public static final String[] RESOLUCIONES = {"800 x 450", "1024 x 576", "1280 x 720"};
    public static final String RESOLUCION_POR_DEFECTO = "1024 x 576";

    private final int ancho;
    private final int alto;
    private final int suelo;
    private final int anchoArco;
    private final int altoArco;
    private final int grosorTravesano;
    private final double escala;

    public Cancha(int ancho, int alto) {
        this.ancho = ancho;
        this.alto = alto;
        this.escala = ancho / 1024.0;
        this.suelo = (int) Math.round(alto * 0.85);
        this.anchoArco = (int) Math.round(80 * escala);
        this.altoArco = (int) Math.round(170 * escala);
        this.grosorTravesano = Math.max(4, (int) Math.round(6 * escala));
    }

    /** Crea la cancha a partir del texto "1024 x 576". */
    public static Cancha desdeResolucion(String resolucion) throws DOPOSoccerException {
        for (String r : RESOLUCIONES) {
            if (r.equals(resolucion)) {
                String[] partes = r.split(" x ");
                return new Cancha(Integer.parseInt(partes[0]), Integer.parseInt(partes[1]));
            }
        }
        throw new DOPOSoccerException(DOPOSoccerException.RESOLUCION_INVALIDA,
                "Valor recibido: " + resolucion);
    }

    public int getAncho() { return ancho; }
    public int getAlto() { return alto; }
    public int getSuelo() { return suelo; }
    public int getAnchoArco() { return anchoArco; }
    public int getAltoArco() { return altoArco; }
    public int getGrosorTravesano() { return grosorTravesano; }
    public double getEscala() { return escala; }

    /** Coordenada Y de la parte superior del travesaño. */
    public int getYTravesano() { return suelo - altoArco; }
}
