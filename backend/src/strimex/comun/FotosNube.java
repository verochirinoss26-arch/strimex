package strimex.comun;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Guarda las fotos de perfil en Cloudinary cuando Strimex corre en la nube (Render borra
 * los archivos del servidor cada vez que se reinicia). Se activa con la variable
 * CLOUDINARY_URL = cloudinary://clave:secreto@nombre. En la PC no se usa.
 */
public final class FotosNube {

    private static final String CARPETA = "strimex";
    private static final HttpClient CLIENTE = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    private static final String CLAVE, SECRETO, NOMBRE;

    static {
        String url = System.getenv("CLOUDINARY_URL");
        Matcher m = url == null ? null : Pattern.compile("^cloudinary://([^:]+):([^@]+)@(.+)$").matcher(url.trim());
        boolean ok = m != null && m.matches();
        CLAVE = ok ? m.group(1) : null;
        SECRETO = ok ? m.group(2) : null;
        NOMBRE = ok ? m.group(3) : null;
    }

    private FotosNube() {}

    public static boolean activa() {
        return NOMBRE != null;
    }

    /** Sube la imagen y devuelve su dirección https. */
    public static String subir(byte[] datos, String nombre) throws IOException {
        long hora = System.currentTimeMillis() / 1000;
        String idPublico = nombre.replaceFirst("\\.[a-z]+$", "");
        String firma = sha1("folder=" + CARPETA + "&public_id=" + idPublico + "&timestamp=" + hora + SECRETO);
        String limite = "----strimex" + Long.toString(System.nanoTime(), 36);
        ByteArrayOutputStream cuerpo = new ByteArrayOutputStream();
        campo(cuerpo, limite, "api_key", CLAVE);
        campo(cuerpo, limite, "timestamp", String.valueOf(hora));
        campo(cuerpo, limite, "folder", CARPETA);
        campo(cuerpo, limite, "public_id", idPublico);
        campo(cuerpo, limite, "signature", firma);
        cuerpo.write(("--" + limite + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + nombre
                + "\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        cuerpo.write(datos);
        cuerpo.write(("\r\n--" + limite + "--\r\n").getBytes(StandardCharsets.UTF_8));
        String respuesta = enviar("image/upload", "multipart/form-data; boundary=" + limite, cuerpo.toByteArray());
        Matcher m = Pattern.compile("\"secure_url\"\\s*:\\s*\"([^\"]+)\"").matcher(respuesta);
        if (!m.find()) throw new IOException("Cloudinary no devolvió la dirección de la imagen.");
        return m.group(1).replace("\\/", "/");
    }

    /** Borra una imagen subida antes (si la dirección es de esta cuenta). */
    public static void borrar(String direccion) {
        Matcher m = Pattern.compile("/image/upload/(?:v\\d+/)?(" + CARPETA + "/[^.]+)\\.[a-z]+$").matcher(direccion);
        if (!activa() || !m.find()) return;
        try {
            long hora = System.currentTimeMillis() / 1000;
            String id = m.group(1);
            String datos = "public_id=" + id + "&timestamp=" + hora + "&api_key=" + CLAVE
                    + "&signature=" + sha1("public_id=" + id + "&timestamp=" + hora + SECRETO);
            enviar("image/destroy", "application/x-www-form-urlencoded", datos.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            System.out.println("No se pudo borrar la foto en Cloudinary: " + e.getMessage());
        }
    }

    private static String enviar(String accion, String tipo, byte[] cuerpo) throws IOException {
        HttpRequest pedido = HttpRequest.newBuilder(URI.create("https://api.cloudinary.com/v1_1/" + NOMBRE + "/" + accion))
                .timeout(Duration.ofSeconds(40)).header("Content-Type", tipo)
                .POST(HttpRequest.BodyPublishers.ofByteArray(cuerpo)).build();
        try {
            HttpResponse<String> r = CLIENTE.send(pedido, HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) throw new IOException("Cloudinary respondió " + r.statusCode() + ": " + r.body());
            return r.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Se interrumpió el envío a Cloudinary.");
        }
    }

    private static void campo(ByteArrayOutputStream o, String limite, String nombre, String valor) throws IOException {
        o.write(("--" + limite + "\r\nContent-Disposition: form-data; name=\"" + nombre + "\"\r\n\r\n" + valor + "\r\n")
                .getBytes(StandardCharsets.UTF_8));
    }

    private static String sha1(String texto) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
