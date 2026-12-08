package strimex.comun;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Sirve la carpeta frontend: las páginas .html salen de frontend/paginas y lo demás
 * (estilos, scripts, portadas, subidas) de su propia carpeta.
 */
public class ArchivosRutas implements HttpHandler {

    private static final Path FRONTEND = Carpeta.ruta("frontend");
    private static final Map<String, String> TIPOS = Map.ofEntries(
            Map.entry("html", "text/html; charset=utf-8"), Map.entry("css", "text/css; charset=utf-8"),
            Map.entry("js", "text/javascript; charset=utf-8"), Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"), Map.entry("png", "image/png"), Map.entry("webp", "image/webp"),
            Map.entry("svg", "image/svg+xml"), Map.entry("ico", "image/x-icon"), Map.entry("mp3", "audio/mpeg"),
            Map.entry("json", "application/json"));

    @Override
    public void handle(HttpExchange ex) throws IOException {
        try {
            String ruta = ex.getRequestURI().getPath();
            if (ruta.equals("/")) ruta = "/ingresar.html";
            Path archivo = (ruta.endsWith(".html") ? FRONTEND.resolve("paginas") : FRONTEND)
                    .resolve(ruta.substring(1)).normalize();
            if (!archivo.startsWith(FRONTEND) || !Files.isRegularFile(archivo)) {
                enviar(ex, 404, "text/html; charset=utf-8", noExiste(ruta).getBytes(StandardCharsets.UTF_8), "no-cache");
                return;
            }
            String nombre = archivo.getFileName().toString();
            String ext = nombre.substring(nombre.lastIndexOf('.') + 1).toLowerCase();
            boolean imagen = ext.matches("jpe?g|png|webp");
            enviar(ex, 200, TIPOS.getOrDefault(ext, "application/octet-stream"), Files.readAllBytes(archivo),
                    imagen ? "max-age=86400" : "no-cache");
        } finally {
            ex.close();
        }
    }

    private static void enviar(HttpExchange ex, int codigo, String tipo, byte[] cuerpo, String cache) throws IOException {
        ex.getResponseHeaders().set("Content-Type", tipo);
        ex.getResponseHeaders().set("Cache-Control", cache);
        ex.sendResponseHeaders(codigo, cuerpo.length);
        try (OutputStream o = ex.getResponseBody()) {
            o.write(cuerpo);
        }
    }

    private static String noExiste(String ruta) {
        return "<!doctype html><meta charset=utf-8><title>No encontrada</title>"
                + "<body style='font-family:sans-serif;background:#fff4f8;color:#4a2040;text-align:center;padding:60px'>"
                + "<h1>Esta página no existe</h1><p>Se pidió: " + ruta.replace("<", "&lt;") + "</p>"
                + "<p><a style='color:#e75a9b' href='/inicio.html'>Volver al inicio</a></p></body>";
    }
}
