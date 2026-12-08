package strimex.actividad;

import strimex.comun.Conexion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Consultas SQL de la tabla comentarios. */
public class OpinionRepositorio {

    public void guardar(int perfilId, int peliculaId, String texto) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("INSERT INTO tb_opinion (id_perfil, id_titulo, texto) VALUES (?,?,?)")) {
            ps.setInt(1, perfilId);
            ps.setInt(2, peliculaId);
            ps.setString(3, texto);
            ps.executeUpdate();
        }
    }

    /** Borra un comentario solo si pertenece al perfil que lo pide. */
    /** Textos que el perfil ya escribió en esa película (para el límite y evitar repetidos). */
    public List<String> textosDe(int perfilId, int peliculaId) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT texto FROM tb_opinion WHERE id_perfil=? AND id_titulo=?")) {
            ps.setInt(1, perfilId);
            ps.setInt(2, peliculaId);
            List<String> r = new java.util.ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) r.add(rs.getString(1));
            }
            return r;
        }
    }

    public boolean borrar(int comentarioId, int perfilId) throws SQLException {
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("DELETE FROM tb_opinion WHERE id = ? AND id_perfil = ?")) {
            ps.setInt(1, comentarioId);
            ps.setInt(2, perfilId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Texto de los comentarios por par perfil-película (para que la IA lea su sentimiento). */
    public Map<Long, String> textosPorPar() throws SQLException {
        Map<Long, String> m = new HashMap<>();
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT id_perfil, id_titulo, texto FROM tb_opinion ORDER BY fecha");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) m.merge(rs.getInt(1) * 1_000_000L + rs.getInt(2), rs.getString(3), (a, b) -> a + " " + b);
        }
        return m;
    }

    public List<Opinion> dePelicula(int peliculaId) throws SQLException {
        String sql = "SELECT co.id, co.id_perfil, p.nombre, p.avatar, p.color, co.texto, "
                + Conexion.sql("DATE_FORMAT(co.fecha, '%d/%m/%Y')", "to_char(co.fecha, 'DD/MM/YYYY')") + ", COALESCE(ca.estrellas, 0) "
                + "FROM tb_opinion co JOIN tb_cuenta_perfil p ON p.id = co.id_perfil "
                + "LEFT JOIN tb_puntaje ca ON ca.id_perfil = co.id_perfil AND ca.id_titulo = co.id_titulo "
                + "WHERE co.id_titulo = ? ORDER BY co.fecha DESC, co.id DESC LIMIT 50";
        List<Opinion> lista = new ArrayList<>();
        try (Connection c = Conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, peliculaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Opinion(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4),
                            rs.getString(5), rs.getString(6), rs.getString(7), rs.getInt(8)));
                }
            }
        }
        return lista;
    }
}
