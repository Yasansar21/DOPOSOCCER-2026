package domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Fábrica de personajes. EXTENSIÓN: para agregar un personaje se crea una
 * subclase de Personaje y se registra aquí; la interfaz toma la lista de nombres
 * de {@link #nombres()}, así que no hay que tocar la capa de presentación.
 */
public class FactoryPersonajes {
    private static final Map<String, Supplier<Personaje>> REGISTRO = new LinkedHashMap<>();

    static {
        registrar("Corea del Sur", CoreaDelSur::new);
        registrar("Camerún", Camerun::new);
        registrar("Nigeria", Nigeria::new);
        registrar("Estados Unidos", EstadosUnidos::new);
    }

    private FactoryPersonajes() {
    }

    public static void registrar(String pais, Supplier<Personaje> fabrica) {
        REGISTRO.put(pais, fabrica);
    }

    public static List<String> nombres() {
        return new ArrayList<>(REGISTRO.keySet());
    }

    public static Personaje crear(String pais) throws DOPOSoccerException {
        Supplier<Personaje> fabrica = REGISTRO.get(pais);
        if (fabrica == null) {
            throw new DOPOSoccerException(DOPOSoccerException.PERSONAJE_NO_DISPONIBLE, "Valor recibido: " + pais);
        }
        return fabrica.get();
    }
}
