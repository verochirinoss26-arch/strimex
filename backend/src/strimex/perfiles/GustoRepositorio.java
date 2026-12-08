package strimex.perfiles;

import strimex.comun.Conexion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Gustos declarados por los perfiles y sus nombres, para la parte de IA. */
public class GustoRepositorio {

    /** Perfil -> géneros que eligió al crear su perfil. */
    public Map<Integer, Set<String>> declarados() throws SQLException {
        Map<Integer, Set<String>> m = new HashMap<>();
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT pg.id_perfil, g.nombre FROM tb_perfil_genero pg JOIN tb_genero g ON g.id = pg.id_genero");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) m.computeIfAbsent(rs.getInt(1), k -> new LinkedHashSet<>()).add(rs.getString(2));
        }
        return m;
    }

    /** Perfil -> nombre visible, por ejemplo "Lucía (lucia45)". */
    public Map<Integer, String> nombresDePerfiles() throws SQLException {
        Map<Integer, String> m = new HashMap<>();
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT p.id, CONCAT(p.nombre, ' (', u.usuario, ')') FROM tb_cuenta_perfil p JOIN tb_cliente u ON u.id = p.id_cliente");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) m.put(rs.getInt(1), rs.getString(2));
        }
        return m;
    }
}
