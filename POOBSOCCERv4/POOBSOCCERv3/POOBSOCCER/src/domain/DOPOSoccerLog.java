package domain;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Log de errores para los programadores. Escribe en logs/doposoccer.log
 * (relativo a la carpeta desde donde se ejecuta el juego).
 * Nunca lanza excepciones: un fallo al escribir el log no debe tumbar el juego.
 */
public final class DOPOSoccerLog {

    private static final Path ARCHIVO = Paths.get("logs", "doposoccer.log");
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private DOPOSoccerLog() {
    }

    public static synchronized void registrar(String contexto, Throwable error) {
        try {
            Files.createDirectories(ARCHIVO.getParent());
            StringWriter texto = new StringWriter();
            PrintWriter pw = new PrintWriter(texto);
            pw.println("[" + LocalDateTime.now().format(FORMATO) + "] " + contexto);
            if (error != null) {
                error.printStackTrace(pw);
            }
            pw.println();
            pw.flush();
            Files.write(ARCHIVO, texto.toString().getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException | RuntimeException e) {
            System.err.println("No se pudo escribir el log: " + e.getMessage());
        }
    }

    public static Path getArchivo() {
        return ARCHIVO;
    }
}
