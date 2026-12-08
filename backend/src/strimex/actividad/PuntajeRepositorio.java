package strimex.actividad;

import strimex.comun.Conexion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Consultas SQL de la tabla calificaciones (estrellas). */
public class PuntajeRepositorio {

    public void guardar(int perfilId, int peliculaId, int estrellas) throws SQLException {
        String sql = "INSERT INTO tb_puntaje (id_perfil, id_titulo, estrellas) VALUES (?,?,?) "
                + Conexion.sql("ON DUPLICATE KEY UPDATE estrellas = VALUES(estrellas), fecha = NOW()",
                        "ON CONFLICT (id_perfil, id_titulo) DO UPDATE SET estrellas = EXCLUDED.estrellas, fecha = NOW()");
        try (Connection c = Conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, perfilId);
            ps.setInt(2, peliculaId);
            ps.setInt(3, estrellas);
            ps.executeUpdate();
        }
    }

    public int estrellas(int perfilId, int peliculaId) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT estrellas FROM tb_puntaje WHERE id_perfil = ? AND id_titulo = ?")) {
            ps.setInt(1, perfilId);
            ps.setInt(2, peliculaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Todas las calificaciones, de la más antigua a la más nueva (para la prueba «lo último que vio»). */
    public List<Puntaje> todasPorFecha() throws SQLException {
        List<Puntaje> lista = new ArrayList<>();
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT id_perfil, id_titulo, estrellas FROM tb_puntaje ORDER BY fecha, id_perfil, id_titulo");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(new Puntaje(rs.getInt(1), rs.getInt(2), rs.getInt(3)));
        }
        return lista;
    }

    /** Los últimos títulos que puntuó el perfil, del más nuevo al más viejo. */
    public List<Puntaje> ultimasDe(int perfilId, int cuantas) throws SQLException {
        List<Puntaje> lista = new ArrayList<>();
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT id_perfil, id_titulo, estrellas FROM tb_puntaje WHERE id_perfil = ? ORDER BY fecha DESC, id_titulo LIMIT ?")) {
            ps.setInt(1, perfilId);
            ps.setInt(2, cuantas);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(new Puntaje(rs.getInt(1), rs.getInt(2), rs.getInt(3)));
            }
        }
        return lista;
    }

    public List<Puntaje> todas() throws SQLException {
        List<Puntaje> lista = new ArrayList<>();
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT id_perfil, id_titulo, estrellas FROM tb_puntaje ORDER BY id_perfil, id_titulo");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(new Puntaje(rs.getInt(1), rs.getInt(2), rs.getInt(3)));
        }
        return lista;
    }
}
