package strimex.catalogo;

import strimex.comun.Conexion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Consultas SQL del catálogo: películas, géneros y plataformas. */
public class TituloRepositorio {

    public Map<Integer, Titulo> todas() throws SQLException {
        Map<Integer, List<String>> generos = new HashMap<>();
        Map<Integer, List<Plataforma>> plataformas = new HashMap<>();
        Map<Integer, double[]> notas = new HashMap<>();
        Map<Integer, Titulo> peliculas = new LinkedHashMap<>();
        try (Connection c = Conexion.abrir()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT pg.id_titulo, g.nombre FROM tb_titulo_genero pg JOIN tb_genero g ON g.id = pg.id_genero ORDER BY pg.id_titulo, pg.orden");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) generos.computeIfAbsent(rs.getInt(1), k -> new ArrayList<>()).add(rs.getString(2));
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT pp.id_titulo, p.id, p.nombre, p.enlace, p.color FROM tb_titulo_plataforma pp JOIN tb_plataforma p ON p.id = pp.id_plataforma ORDER BY pp.id_titulo, p.id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    plataformas.computeIfAbsent(rs.getInt(1), k -> new ArrayList<>())
                            .add(new Plataforma(rs.getInt(2), rs.getString(3), rs.getString(4), rs.getString(5)));
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id_titulo, AVG(estrellas), COUNT(*) FROM tb_puntaje GROUP BY id_titulo");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) notas.put(rs.getInt(1), new double[]{rs.getDouble(2), rs.getInt(3)});
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM tb_titulo ORDER BY anio DESC, id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    double[] n = notas.getOrDefault(id, new double[]{0, 0});
                    peliculas.put(id, new Titulo(id, rs.getString("titulo"), rs.getInt("anio"), rs.getString("tipo"),
                            rs.getInt("minutos_duracion"), rs.getString("clasificacion"), rs.getString("descripcion"),
                            rs.getString("portada"), rs.getString("trailer"), rs.getString("idioma_trailer"), generos.getOrDefault(id, List.of()),
                            plataformas.getOrDefault(id, List.of()), n[0], (int) n[1]));
                }
            }
        }
        return peliculas;
    }

    public List<String> generos() throws SQLException {
        List<String> lista = new ArrayList<>();
        try (Connection c = Conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT nombre FROM tb_genero ORDER BY nombre");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(rs.getString(1));
        }
        return lista;
    }
}
