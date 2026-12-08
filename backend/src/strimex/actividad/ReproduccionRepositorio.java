package strimex.actividad;

import strimex.comun.Conexion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Consultas SQL de la tabla vistas (películas que cada perfil ya vio). */
public class ReproduccionRepositorio {

    public void marcar(int perfilId, int peliculaId, int minutos) throws SQLException {
        String sql = "INSERT INTO tb_reproduccion (id_perfil, id_titulo, minutos) VALUES (?,?,?) "
                + Conexion.sql("ON DUPLICATE KEY UPDATE fecha_visto = NOW()",
                        "ON CONFLICT (id_perfil, id_titulo) DO UPDATE SET fecha_visto = NOW()");
        try (Connection c = Conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, perfilId);
            ps.setInt(2, peliculaId);
            ps.setInt(3, minutos);
            ps.executeUpdate();
        }
    }

    public void quitar(int perfilId, int peliculaId) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("DELETE FROM tb_reproduccion WHERE id_perfil = ? AND id_titulo = ?")) {
            ps.setInt(1, perfilId);
            ps.setInt(2, peliculaId);
            ps.executeUpdate();
        }
    }

    public boolean existe(int perfilId, int peliculaId) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM tb_reproduccion WHERE id_perfil = ? AND id_titulo = ?")) {
            ps.setInt(1, perfilId);
            ps.setInt(2, peliculaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Películas vistas por un perfil, de la más reciente a la más antigua. */
    public Set<Integer> dePerfil(int perfilId) throws SQLException {
        Set<Integer> ids = new LinkedHashSet<>();
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT id_titulo FROM tb_reproduccion WHERE id_perfil = ? ORDER BY fecha_visto DESC, id_titulo")) {
            ps.setInt(1, perfilId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        }
        return ids;
    }

    /** Minutos vistos por perfil y película (sirve para medir el tiempo de visualización). */
    public Map<Integer, Map<Integer, Integer>> minutos() throws SQLException {
        Map<Integer, Map<Integer, Integer>> m = new HashMap<>();
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT id_perfil, id_titulo, minutos FROM tb_reproduccion");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) m.computeIfAbsent(rs.getInt(1), k -> new HashMap<>()).put(rs.getInt(2), rs.getInt(3));
        }
        return m;
    }
}
