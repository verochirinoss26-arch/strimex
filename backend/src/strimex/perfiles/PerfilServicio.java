package strimex.perfiles;

import strimex.catalogo.TituloRepositorio;
import strimex.comun.Carpeta;
import strimex.comun.ErrorUsuario;
import strimex.comun.FotosNube;
import strimex.comun.Validador;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Crear, editar, borrar y elegir perfiles (como en las plataformas de streaming). */
public class PerfilServicio {

    public static final int MAXIMO_PERFILES = 5;
    private static final List<String> AVATARES = List.of("🌷", "🌸", "🌻", "🍓", "🍒", "🧁", "🍩", "⭐", "🌙", "🌈", "🎀", "💖");
    private static final List<String> COLORES = List.of("#ffb3cf", "#c4b0f5", "#9fe0cb", "#ffc99a", "#a9cdfa", "#ffe08f");
    private static final List<String> IDIOMAS = List.of("Español", "Inglés", "Japonés");

    private final PerfilRepositorio perfiles = new PerfilRepositorio();
    private final TituloRepositorio peliculas = new TituloRepositorio();

    public List<Perfil> listar(int usuarioId) throws SQLException {
        return perfiles.listar(usuarioId);
    }

    public Perfil obtenerDelUsuario(int perfilId, int usuarioId) throws SQLException {
        Perfil p = perfiles.obtener(perfilId);
        if (p == null || p.usuarioId() != usuarioId)
            throw new ErrorUsuario("Ese perfil no existe o no es de tu cuenta.", null, 404);
        return p;
    }

    public Perfil crear(int usuarioId, Map<String, Object> datos) throws SQLException {
        if (perfiles.listar(usuarioId).size() >= MAXIMO_PERFILES)
            throw new ErrorUsuario("Ya tienes " + MAXIMO_PERFILES + " perfiles, que es el máximo. Borra uno para crear otro.");
        Perfil p = leerDatos(0, usuarioId, datos);
        int id = perfiles.crear(p);
        return perfiles.obtener(id);
    }

    public Perfil editar(int usuarioId, int perfilId, Map<String, Object> datos) throws SQLException {
        obtenerDelUsuario(perfilId, usuarioId);
        Perfil p = leerDatos(perfilId, usuarioId, datos);
        perfiles.editar(p);
        return perfiles.obtener(perfilId);
    }

    public void borrar(int usuarioId, int perfilId) throws SQLException {
        obtenerDelUsuario(perfilId, usuarioId);
        if (perfiles.listar(usuarioId).size() <= 1)
            throw new ErrorUsuario("No puedes borrar tu único perfil. Crea otro primero.");
        Perfil p = perfiles.obtener(perfilId);
        perfiles.borrar(perfilId, usuarioId);
        borrarArchivo(p.foto());
        borrarArchivo(p.fondo());
    }

    /** Tamaño máximo de cada foto subida. */
    public static final int MAXIMO_BYTES = 3 * 1024 * 1024;

    /**
     * Guarda la foto de perfil (tipo "foto") o la de fondo (tipo "fondo") en frontend/subidas
     * (en la nube, en Cloudinary).
     * Solo acepta JPG, PNG o WEBP: se revisan los primeros bytes, no el nombre del archivo.
     */
    public Perfil subirImagen(int usuarioId, int perfilId, String tipo, byte[] datos) throws SQLException {
        obtenerDelUsuario(perfilId, usuarioId);
        if (!tipo.equals("foto") && !tipo.equals("fondo")) throw new ErrorUsuario("Tipo de imagen desconocido.", "tipo");
        if (datos.length == 0) throw new ErrorUsuario("No llegó ninguna imagen.", tipo);
        if (datos.length > MAXIMO_BYTES) throw new ErrorUsuario("La imagen pesa más de 3 MB. Elige una más liviana.", tipo, 413);
        String ext = extension(datos);
        if (ext == null) throw new ErrorUsuario("Solo se aceptan imágenes JPG, PNG o WEBP.", tipo);
        String nombre = "perfil" + perfilId + "-" + tipo + "-" + Long.toString(System.nanoTime(), 36) + "." + ext;
        String ruta;
        try {
            if (FotosNube.activa()) {
                ruta = FotosNube.subir(datos, nombre);
            } else {
                Files.createDirectories(SUBIDAS);
                Files.write(SUBIDAS.resolve(nombre), datos);
                ruta = "subidas/" + nombre;
            }
        } catch (IOException e) {
            throw new ErrorUsuario("No se pudo guardar la imagen: " + e.getMessage(), tipo, 500);
        }
        String anterior = perfiles.cambiarImagen(perfilId, usuarioId, tipo, ruta);
        borrarArchivo(anterior);
        return perfiles.obtener(perfilId);
    }

    /** Quita la foto o el fondo y vuelve al dibujito y al color. */
    public Perfil quitarImagen(int usuarioId, int perfilId, String tipo) throws SQLException {
        obtenerDelUsuario(perfilId, usuarioId);
        if (!tipo.equals("foto") && !tipo.equals("fondo")) throw new ErrorUsuario("Tipo de imagen desconocido.", "tipo");
        borrarArchivo(perfiles.cambiarImagen(perfilId, usuarioId, tipo, null));
        return perfiles.obtener(perfilId);
    }

    private static final Path SUBIDAS = Carpeta.ruta("frontend", "subidas");

    private static String extension(byte[] d) {
        if (d.length > 3 && (d[0] & 0xff) == 0xFF && (d[1] & 0xff) == 0xD8 && (d[2] & 0xff) == 0xFF) return "jpg";
        if (d.length > 8 && (d[0] & 0xff) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') return "png";
        if (d.length > 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') return "webp";
        return null;
    }

    private static void borrarArchivo(String ruta) {
        if (ruta != null && ruta.startsWith("https://")) FotosNube.borrar(ruta);
        if (ruta == null || !ruta.startsWith("subidas/")) return;
        Path archivo = SUBIDAS.resolve(ruta.substring("subidas/".length())).normalize();
        if (!archivo.startsWith(SUBIDAS)) return;
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException e) {
            System.out.println("No se pudo borrar " + archivo + ": " + e.getMessage());
        }
    }

    private Perfil leerDatos(int perfilId, int usuarioId, Map<String, Object> datos) throws SQLException {
        String nombre = Validador.nombrePerfil(String.valueOf(datos.getOrDefault("nombre", "")));
        if (perfiles.existeNombre(usuarioId, nombre, perfilId))
            throw new ErrorUsuario("Ya tienes un perfil llamado " + nombre + ". Usa otro nombre.", "nombre", 409);

        String avatar = String.valueOf(datos.getOrDefault("avatar", AVATARES.get(0)));
        if (!AVATARES.contains(avatar)) avatar = AVATARES.get(0);
        String color = String.valueOf(datos.getOrDefault("color", COLORES.get(0)));
        if (!COLORES.contains(color)) color = COLORES.get(0);
        String idioma = String.valueOf(datos.getOrDefault("idioma", "Español"));
        if (!IDIOMAS.contains(idioma)) idioma = "Español";
        boolean infantil = Boolean.TRUE.equals(datos.get("infantil"));

        Set<String> validos = new LinkedHashSet<>(peliculas.generos());
        List<String> gustos = new ArrayList<>();
        if (datos.get("gustos") instanceof List<?> lista) {
            for (Object g : lista) {
                String s = String.valueOf(g);
                if (validos.contains(s) && !gustos.contains(s)) gustos.add(s);
            }
        }
        if (gustos.size() < 3) throw new ErrorUsuario("Elige al menos 3 gustos (llevas " + gustos.size() + ").", "gustos");
        if (gustos.size() > 6) throw new ErrorUsuario("Elige como máximo 6 gustos (llevas " + gustos.size() + ").", "gustos");
        return new Perfil(perfilId, usuarioId, nombre, avatar, color, null, null, infantil, idioma, gustos);
    }

    public static List<String> avatares() {
        return AVATARES;
    }

    public static List<String> colores() {
        return COLORES;
    }
}
