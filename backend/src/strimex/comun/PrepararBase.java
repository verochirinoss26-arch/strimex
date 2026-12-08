package strimex.comun;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Si la base strimex todavía no existe, la crea con base_datos/1-tablas.sql
 * y base_datos/2-datos.sql (en la nube, con los de base_datos/nube). Si ya existe no toca nada.
 */
public final class PrepararBase {

    private PrepararBase() {}

    public static void preparar() {
        if (Conexion.POSTGRES) {
            prepararNube();
            return;
        }
        String url = Conexion.propiedad("url", "");
        String base = url.replaceFirst("^jdbc:mysql://[^/?]+/([^?]*).*$", "$1");
        String servidor = url.replaceFirst("(jdbc:mysql://[^/?]+)/[^?]*", "$1/");
        servidor += (servidor.contains("?") ? "&" : "?") + "allowMultiQueries=true";
        try (Connection c = DriverManager.getConnection(servidor, Conexion.propiedad("usuario", "root"),
                Conexion.propiedad("clave", ""));
             Statement st = c.createStatement()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM information_schema.tables "
                    + "WHERE table_schema = ? AND table_name = 'tb_titulo'")) {
                ps.setString(1, base);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) return;
                }
            }
            st.execute(leer("1-tablas.sql"));
            st.execute(leer("2-datos.sql"));
            System.out.println("Base " + base + " creada con los datos de ejemplo.");
        } catch (SQLException e) {
            System.out.println("No se pudo revisar la base: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("Faltan los archivos de base_datos: " + e.getMessage());
        }
    }

    private static void prepararNube() {
        try (Connection c = Conexion.abrir(); Statement st = c.createStatement()) {
            try (ResultSet rs = st.executeQuery("SELECT to_regclass('public.tb_titulo') IS NOT NULL")) {
                rs.next();
                if (rs.getBoolean(1)) return;
            }
            c.setAutoCommit(false);
            st.execute(leer("nube", "1-tablas.sql"));
            st.execute(leer("nube", "2-datos.sql"));
            c.commit();
            System.out.println("Base de la nube creada con los datos de ejemplo.");
        } catch (SQLException e) {
            System.out.println("No se pudo preparar la base de la nube: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("Faltan los archivos de base_datos/nube: " + e.getMessage());
        }
    }

    private static String leer(String... partes) throws IOException {
        String[] ruta = new String[partes.length + 1];
        ruta[0] = "base_datos";
        System.arraycopy(partes, 0, ruta, 1, partes.length);
        return Files.readString(Carpeta.ruta(ruta), StandardCharsets.UTF_8);
    }
}
