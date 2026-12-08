package strimex.cuentas;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import strimex.comun.Conexion;

/** SQL de la tabla tb_cliente. */
public class ClienteRepositorio {

    /** Lo que hace falta para revisar un ingreso: la cuenta, su contraseña y su bloqueo. */
    public record Acceso(Cliente cliente, String contrasenaCifrada, int fallos, int bloqueos, long segundosBloqueo) {}

    public boolean existeUsuario(String usuario) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM tb_cliente WHERE LOWER(usuario) = LOWER(?) LIMIT 1")) {
            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insertar(String usuario, String contrasenaCifrada) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("INSERT INTO tb_cliente (usuario, contrasena_cifrada) VALUES (?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, usuario);
            ps.setString(2, contrasenaCifrada);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Los segundos de bloqueo los calcula la base de datos para no depender del reloj de Java. */
    public Acceso buscarAcceso(String usuario) throws SQLException {
        String sql = "SELECT id, usuario, contrasena_cifrada, fallos_login, bloqueos, "
                + Conexion.sql("GREATEST(0, IFNULL(TIMESTAMPDIFF(SECOND, NOW(), bloqueo_fin), 0)) AS espera ",
                        "GREATEST(0, COALESCE(CEIL(EXTRACT(EPOCH FROM (bloqueo_fin - LOCALTIMESTAMP)))::int, 0)) AS espera ")
                + "FROM tb_cliente WHERE LOWER(usuario) = LOWER(?) LIMIT 1";
        try (Connection c = Conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new Acceso(new Cliente(rs.getInt("id"), rs.getString("usuario")), rs.getString("contrasena_cifrada"),
                        rs.getInt("fallos_login"), rs.getInt("bloqueos"), rs.getLong("espera"));
            }
        }
    }

    /** Guarda un fallo; con segundosEspera mayor que 0 además bloquea la cuenta ese tiempo. */
    public void anotarFallo(int id, int fallos, int bloqueos, int segundosEspera) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE tb_cliente SET fallos_login = ?, bloqueos = ?, "
                     + Conexion.sql("bloqueo_fin = IF(? > 0, NOW() + INTERVAL ? SECOND, bloqueo_fin) WHERE id = ?",
                             "bloqueo_fin = CASE WHEN ? > 0 THEN LOCALTIMESTAMP + make_interval(secs => ?) ELSE bloqueo_fin END WHERE id = ?"))) {
            ps.setInt(1, fallos);
            ps.setInt(2, bloqueos);
            ps.setInt(3, segundosEspera);
            ps.setInt(4, segundosEspera);
            ps.setInt(5, id);
            ps.executeUpdate();
        }
    }

    public void reiniciarFallos(int id) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE tb_cliente SET fallos_login = 0, bloqueos = 0, bloqueo_fin = NULL WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public Cliente obtener(int id) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT id, usuario FROM tb_cliente WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Cliente(rs.getInt("id"), rs.getString("usuario")) : null;
            }
        }
    }
}
