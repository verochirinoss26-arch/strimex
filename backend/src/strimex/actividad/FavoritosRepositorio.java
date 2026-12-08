package strimex.actividad;

import strimex.comun.Conexion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Set;

/** Consultas SQL de la tabla mi_lista. */
public class FavoritosRepositorio {

    public void agregar(int perfilId, int peliculaId) throws SQLException {
        ejecutar(Conexion.sql("INSERT IGNORE INTO tb_favoritos (id_perfil, id_titulo) VALUES (?,?)",
                "INSERT INTO tb_favoritos (id_perfil, id_titulo) VALUES (?,?) ON CONFLICT DO NOTHING"), perfilId, peliculaId);
    }

    public void quitar(int perfilId, int peliculaId) throws SQLException {
        ejecutar("DELETE FROM tb_favoritos WHERE id_perfil = ? AND id_titulo = ?", perfilId, peliculaId);
    }

    public boolean contiene(int perfilId, int peliculaId) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM tb_favoritos WHERE id_perfil = ? AND id_titulo = ?")) {
            ps.setInt(1, perfilId);
            ps.setInt(2, peliculaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Set<Integer> dePerfil(int perfilId) throws SQLException {
        Set<Integer> ids = new LinkedHashSet<>();
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT id_titulo FROM tb_favoritos WHERE id_perfil = ? ORDER BY fecha_agregado DESC")) {
            ps.setInt(1, perfilId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        }
        return ids;
    }

    private void ejecutar(String sql, int perfilId, int peliculaId) throws SQLException {
        try (Connection c = Conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, perfilId);
            ps.setInt(2, peliculaId);
            ps.executeUpdate();
        }
    }
}
