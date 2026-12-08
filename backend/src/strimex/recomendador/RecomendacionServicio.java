package strimex.recomendador;

import strimex.actividad.FavoritosRepositorio;
import strimex.actividad.OpinionRepositorio;
import strimex.actividad.Puntaje;
import strimex.actividad.PuntajeRepositorio;
import strimex.actividad.ReproduccionRepositorio;
import strimex.catalogo.Titulo;
import strimex.comun.Json;
import strimex.perfiles.GustoRepositorio;
import strimex.perfiles.Perfil;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Arma las filas del inicio, la pantalla "Mi rincón" y las pruebas de Arbolito. */
public class RecomendacionServicio {

    private final PuntajeRepositorio calificacionDAO = new PuntajeRepositorio();
    private final GustoRepositorio gustoDAO = new GustoRepositorio();
    private final ReproduccionRepositorio vistaDAO = new ReproduccionRepositorio();
    private final FavoritosRepositorio listaDAO = new FavoritosRepositorio();
    private final OpinionRepositorio comentarioDAO = new OpinionRepositorio();

    private static volatile Map<String, Object> metricasGuardadas;
    private static volatile String firmaGuardada;
    private final strimex.recomendador.MetricasRepositorio metricasDAO = new strimex.recomendador.MetricasRepositorio();

    private record Contexto(Map<Integer, Titulo> peliculas, DatosEntrenamiento datos, List<Senal> senales,
                            Map<Long, String> comentarios, RecomendadorHibrido hibrido, Map<Integer, String> nombres) {}

    /** La IA aprende de estrellas, de lo que se vio (minutos) y del sentimiento de los comentarios. */
    private static volatile Contexto guardado;
    private static volatile long versionGuardada = -1;

    /**
     * El modelo se entrena una vez y se comparte entre todas las personas.
     * Solo se vuelve a entrenar cuando alguien califica, comenta, ve algo o cambia un perfil.
     */
    private Contexto contexto() throws SQLException {
        long v = CacheDatos.version();
        if (versionGuardada != v) {
            synchronized (RecomendacionServicio.class) {
                if (versionGuardada != v) {
                    guardado = entrenar();
                    versionGuardada = v;
                }
            }
        }
        return guardado;
    }

    /** Entrena el modelo por adelantado (al arrancar), para que la primera persona no espere. */
    public void precalentar() throws SQLException {
        contexto();
    }

    private Contexto entrenar() throws SQLException {
        Map<Integer, Titulo> peliculas = CacheDatos.peliculas();
        Map<Long, String> comentarios = comentarioDAO.textosPorPar();
        List<Puntaje> calificaciones = calificacionDAO.todas();
        List<Senal> senales = CombinadorSenales.combinar(peliculas, calificaciones, vistaDAO.minutos(), comentarios, Set.of());
        DatosEntrenamiento datos = new DatosEntrenamiento(peliculas, senales, gustoDAO.declarados());
        return new Contexto(peliculas, datos, senales, comentarios, new RecomendadorHibrido(datos).aprenderPesos(), gustoDAO.nombresDePerfiles());
    }

    public Map<String, Object> inicio(Perfil perfil) throws SQLException {
        Contexto cx = contexto();
        int id = perfil.id();
        Set<Integer> vistas = vistaDAO.dePerfil(id);
        Set<Integer> lista = listaDAO.dePerfil(id);
        List<Recomendacion> paraTi = cx.hibrido().recomendar(id, cx.peliculas().values(), vistas, perfil.infantil(), 14, cx.nombres());

        List<Map<String, Object>> filas = new ArrayList<>();
        filas.add(fila("para-ti", "Recomendado para ti", "según tus gustos y perfiles parecidos", paraTi));

        Integer base = ultimaQueLeGusto(cx.datos(), vistas, id);
        if (base != null) {
            Titulo p = cx.peliculas().get(base);
            filas.add(fila("porque", "Porque viste «" + p.titulo() + "»", "mismos géneros",
                    parecidas(p, cx.peliculas().values(), vistas, perfil.infantil())));
        }
        List<Recomendacion> series = new ArrayList<>();
        for (Recomendacion r : cx.hibrido().recomendar(id, cx.peliculas().values(), vistas, perfil.infantil(), 60, cx.nombres())) {
            if ("Serie".equals(r.pelicula().tipo()) && series.size() < 10) series.add(r);
        }
        filas.add(fila("series", "Series para ti", "", series));
        filas.add(fila("estrenos", "Estrenos 2026", "lo nuevo del año", filtrar(cx, perfil, p -> p.anio() == 2026)));
        filas.add(fila("populares", "Lo más popular", "lo que el sistema anterior mostraba a todos", populares(cx, perfil)));
        if (!lista.isEmpty()) filas.add(fila("mi-lista", "Favoritos", "lo que guardaste para después", deIds(cx, lista, perfil)));
        if (!vistas.isEmpty()) filas.add(fila("vistas", "Ya las viste", "califícalas para mejorar tus recomendaciones", deIds(cx, vistas, perfil)));

        return Json.objeto("destacada", paraTi.isEmpty() ? null : paraTi.get(0), "filas", filas,
                "vistas", vistas, "lista", lista);
    }

    public Map<String, Object> misGustos(Perfil perfil) throws SQLException {
        Contexto cx = contexto();
        int id = perfil.id();
        RecomendadorHibrido h = cx.hibrido();
        Set<Integer> vistas = vistaDAO.dePerfil(id);

        List<Map<String, Object>> vecinos = new ArrayList<>();
        for (Vecino v : h.colaborativo().vecinos(id)) {
            if (vecinos.size() >= 8) break;
            vecinos.add(Json.objeto("nombre", cx.nombres().getOrDefault(v.perfilId(), "Perfil " + v.perfilId()),
                    "parecido", Math.round(v.similitud() * 100), "enComun", v.enComun()));
        }
        ArbolDecision arbol = h.arbolDe(id);
        Map<Integer, Double> mias = cx.datos().valoresDe(id);
        double promedio = mias.isEmpty() ? 0 : mias.values().stream().mapToDouble(Double::doubleValue).average().orElse(0);
        Map<String, Integer> fuentes = new LinkedHashMap<>();
        fuentes.put(Senal.ESTRELLAS, 0);
        fuentes.put(Senal.VISTA, 0);
        fuentes.put(Senal.COMENTARIO, 0);
        for (Senal s : cx.senales()) {
            if (s.perfilId() == id && !s.fuente().equals(Senal.COMENTARIO)) fuentes.merge(s.fuente(), 1, Integer::sum);
        }
        for (Long par : cx.comentarios().keySet()) if (par / 1_000_000L == id) fuentes.merge(Senal.COMENTARIO, 1, Integer::sum);
        List<Map<String, Object>> sentimientos = new ArrayList<>();
        for (Map.Entry<Long, String> c : cx.comentarios().entrySet()) {
            if (c.getKey() / 1_000_000L != id) continue;
            Titulo p = cx.peliculas().get((int) (c.getKey() % 1_000_000L));
            double s = AnalizadorSentimiento.analizar(c.getValue());
            sentimientos.add(Json.objeto("pelicula", p == null ? "" : p.titulo(), "texto", c.getValue(),
                    "sentimiento", Math.round(s * 100), "etiqueta", AnalizadorSentimiento.etiqueta(s)));
        }
        int minutos = 0;
        for (int v : vistas) {
            Titulo p = cx.peliculas().get(v);
            if (p != null) minutos += "Serie".equals(p.tipo()) ? p.duracionMin() * 8 : p.duracionMin();
        }
        List<Map<String, Object>> ultimas = new ArrayList<>();
        for (Puntaje c : calificacionDAO.ultimasDe(id, 4)) {
            Titulo p = cx.peliculas().get(c.peliculaId());
            if (p != null) ultimas.add(Json.objeto("titulo", p, "estrellas", c.estrellas()));
        }
        return Json.objeto(
                "ultimas", ultimas,
                "generos", h.contenido().generosFavoritos(id, 6),
                "vecinos", vecinos,
                "porque", h.recomendar(id, cx.peliculas().values(), vistas, perfil.infantil(), 6, cx.nombres()),
                "arbolTexto", arbol.dibujar(),
                "arbol", arbol.aMapa(),
                "importancia", arbol.importancia(),
                "nodos", arbol.contarNodos(),
                "profundidad", arbol.profundidad(),
                "fuentes", fuentes,
                "sentimientos", sentimientos,
                "resumen", Json.objeto("vistas", vistas.size(), "calificadas", fuentes.get(Senal.ESTRELLAS),
                        "promedio", Math.round(promedio * 10) / 10.0, "horas", Math.round(minutos / 60.0)));
    }

    /** Prueba «lo último que vio». Se calcula una vez y se guarda; "recalcular" la vuelve a correr.
     *  Si dos personas la piden a la vez, la segunda espera y recibe el mismo resultado. */
    public synchronized Map<String, Object> metricas(boolean recalcular) throws SQLException {
        if (metricasGuardadas != null && !recalcular) return metricasGuardadas;
        // Con los mismos datos el resultado es idéntico (semillas fijas): se reutiliza el guardado
        // en la base y no se gasta un minuto de procesador cada vez que el servidor despierta.
        String firma = "ultimos-" + metricasDAO.firmaActual();
        if (metricasGuardadas != null && firma.equals(firmaGuardada)) return metricasGuardadas;
        String guardado = metricasDAO.leer(firma);
        if (guardado != null) {
            metricasGuardadas = Json.leerObjeto(guardado);
            firmaGuardada = firma;
            return metricasGuardadas;
        }
        Map<Integer, Titulo> peliculas = CacheDatos.peliculas();
        metricasGuardadas = new PruebaUltimos().ejecutar(peliculas, calificacionDAO.todasPorFecha(),
                gustoDAO.declarados(), vistaDAO.minutos(), comentarioDAO.textosPorPar());
        firmaGuardada = firma;
        metricasDAO.guardar(firma, Json.escribir(metricasGuardadas));
        return metricasGuardadas;
    }

    /** Prueba en vivo: esconde 3 favoritos del perfil, vuelve a entrenar y muestra si los encuentra. */
    public synchronized Map<String, Object> enVivo(int perfilId, int vuelta) throws SQLException {
        return new PruebaUltimos().enVivo(perfilId, vuelta, CacheDatos.peliculas(), calificacionDAO.todas(),
                gustoDAO.declarados(), vistaDAO.minutos(), comentarioDAO.textosPorPar(), gustoDAO.nombresDePerfiles());
    }

    /** Perfiles con suficientes favoritos para la prueba en vivo: primero los de la cuenta que mira. */
    public List<Map<String, Object>> perfilesParaPrueba(Perfil actual) throws SQLException {
        List<Map<String, Object>> lista = new ArrayList<>();
        try (java.sql.Connection c = strimex.comun.Conexion.abrir();
             java.sql.PreparedStatement ps = c.prepareStatement(
                     "SELECT p.id, p.nombre, p.avatar, p.id_cliente = ? FROM tb_cuenta_perfil p "
                     + "JOIN tb_puntaje u ON u.id_perfil = p.id AND u.estrellas >= 4 "
                     + "GROUP BY p.id, p.nombre, p.avatar, p.id_cliente HAVING COUNT(*) >= 6 "
                     + "ORDER BY p.id_cliente = ? DESC, p.id")) {
            ps.setInt(1, actual.usuarioId());
            ps.setInt(2, actual.usuarioId());
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(Json.objeto("id", rs.getInt(1), "nombre", rs.getString(2),
                        "avatar", rs.getString(3), "tuyo", rs.getBoolean(4)));
            }
        }
        return lista;
    }

    /** Tipo y género que eligió la persona en los botones del inicio ("Todo" o vacío = sin filtro). */
    private static boolean pasa(Titulo p, String tipo, String genero) {
        boolean okTipo = switch (tipo == null ? "" : tipo) {
            case "Película", "Serie" -> tipo.equals(p.tipo()) && !p.generos().contains("Anime");
            case "Anime" -> p.generos().contains("Anime");
            default -> true;
        };
        return okTipo && (genero == null || genero.isBlank() || p.generos().contains(genero));
    }

    private static String nombreTipo(String tipo) {
        return switch (tipo == null ? "" : tipo) {
            case "Película" -> "Películas";
            case "Serie" -> "Series";
            case "Anime" -> "Anime";
            default -> "";
        };
    }

    /** Inicio filtrado por los botones: la IA sigue ordenando y explicando, pero solo dentro de lo elegido. */
    public Map<String, Object> explorar(Perfil perfil, String tipo, String genero) throws SQLException {
        Contexto cx = contexto();
        int id = perfil.id();
        Set<Integer> vistas = vistaDAO.dePerfil(id);
        List<Titulo> elegidas = new ArrayList<>();
        for (Titulo p : cx.peliculas().values()) {
            if (pasa(p, tipo, genero) && (!perfil.infantil() || p.aptaParaNinos())) elegidas.add(p);
        }
        String nombre = String.join(" · ", java.util.stream.Stream.of(nombreTipo(tipo), genero == null ? "" : genero)
                .filter(x -> !x.isBlank()).toList());
        List<Recomendacion> paraTi = cx.hibrido().recomendar(id, elegidas, vistas, perfil.infantil(), elegidas.size(), cx.nombres());
        List<Map<String, Object>> filas = new ArrayList<>();
        filas.add(fila("para-ti", "Recomendado para ti · " + nombre, "la IA lo ordena según tus gustos", paraTi));
        boolean sinTipo = tipo == null || tipo.isBlank() || "Todo".equals(tipo);
        if (sinTipo) {
            for (String t : List.of("Película", "Serie", "Anime")) {
                List<Recomendacion> parte = new ArrayList<>();
                for (Recomendacion r : paraTi) if (pasa(r.pelicula(), t, null)) parte.add(r);
                if (!parte.isEmpty() && parte.size() < paraTi.size()) filas.add(fila("tipo-" + t, nombreTipo(t) + " · " + genero, "", parte));
            }
        }
        List<Titulo> yaVistas = new ArrayList<>();
        for (Titulo p : elegidas) if (vistas.contains(p.id())) yaVistas.add(p);
        if (!yaVistas.isEmpty()) filas.add(fila("vistas", "Ya las viste · " + nombre, "califícalas para mejorar tus recomendaciones", yaVistas));
        return Json.objeto("filas", filas, "total", elegidas.size(), "nombre", nombre, "vistas", vistas, "lista", listaDAO.dePerfil(id));
    }

    /** Géneros para los botones y los abanicos: cuántos títulos tiene cada uno, sus portadas y tres que no se repiten entre géneros. */
    public List<Map<String, Object>> categorias(Perfil perfil) throws SQLException {
        Contexto cx = contexto();
        Map<String, List<Titulo>> porGenero = new java.util.TreeMap<>();
        for (Titulo p : cx.peliculas().values()) {
            if (perfil.infantil() && !p.aptaParaNinos()) continue;
            for (String g : p.generos()) porGenero.computeIfAbsent(g, k -> new ArrayList<>()).add(p);
        }
        Map<String, List<String>> conPortada = new LinkedHashMap<>();
        for (Map.Entry<String, List<Titulo>> e : porGenero.entrySet()) {
            List<Titulo> orden = OrdenRecursivo.ordenar(e.getValue(), (a, b) -> Double.compare(
                    cx.hibrido().popular().popularidad(b.id()), cx.hibrido().popular().popularidad(a.id())));
            List<String> portadas = new ArrayList<>();
            for (Titulo p : orden) if (p.portada() != null) portadas.add(p.portada());
            conPortada.put(e.getKey(), portadas);
        }
        // Los géneros con menos títulos eligen primero, así también les tocan portadas propias.
        Map<String, List<String>> abanicos = new java.util.HashMap<>();
        Set<String> usadas = new java.util.HashSet<>();
        List<String> pocosPrimero = new ArrayList<>(conPortada.keySet());
        pocosPrimero.sort(java.util.Comparator.comparingInt(g -> porGenero.get(g).size()));
        for (String g : pocosPrimero) {
            List<String> tres = new ArrayList<>();
            for (String f : conPortada.get(g)) if (tres.size() < 3 && usadas.add(f)) tres.add(f);
            for (String f : conPortada.get(g)) if (tres.size() < 3 && !tres.contains(f)) tres.add(f);
            abanicos.put(g, tres);
        }
        List<Map<String, Object>> r = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : conPortada.entrySet()) {
            List<String> portadas = e.getValue();
            r.add(Json.objeto("nombre", e.getKey(), "cantidad", porGenero.get(e.getKey()).size(),
                    "portadas", portadas.subList(0, Math.min(6, portadas.size())), "abanico", abanicos.get(e.getKey())));
        }
        return r;
    }

    private Integer ultimaQueLeGusto(DatosEntrenamiento datos, Set<Integer> vistas, int perfilId) {
        Map<Integer, Double> mias = datos.valoresDe(perfilId);
        for (int v : vistas) if (mias.getOrDefault(v, 0.0) >= 4) return v;
        return vistas.isEmpty() ? null : vistas.iterator().next();
    }

    private List<Titulo> parecidas(Titulo base, Iterable<Titulo> todas, Set<Integer> vistas, boolean infantil) {
        Map<String, Double> vb = FiltradoContenido.vectorDePelicula(base);
        List<Map.Entry<Titulo, Double>> lista = new ArrayList<>();
        for (Titulo p : todas) {
            if (p.id() == base.id() || vistas.contains(p.id()) || (infantil && !p.aptaParaNinos())) continue;
            double s = Similitud.coseno(vb, FiltradoContenido.vectorDePelicula(p)) + p.promedio() / 50;
            if (s > 0.3) lista.add(Map.entry(p, s));
        }
        List<Titulo> r = new ArrayList<>();
        for (Map.Entry<Titulo, Double> e : OrdenRecursivo.ordenar(lista, (a, b) -> Double.compare(b.getValue(), a.getValue()))) {
            if (r.size() >= 10) break;
            r.add(e.getKey());
        }
        return r;
    }

    private List<Titulo> populares(Contexto cx, Perfil perfil) {
        List<Titulo> lista = filtrar(cx, perfil, p -> true);
        return OrdenRecursivo.ordenar(lista, (a, b) -> Double.compare(
                cx.hibrido().popular().popularidad(b.id()), cx.hibrido().popular().popularidad(a.id()))).subList(0, Math.min(12, lista.size()));
    }

    private List<Titulo> filtrar(Contexto cx, Perfil perfil, java.util.function.Predicate<Titulo> condicion) {
        List<Titulo> r = new ArrayList<>();
        for (Titulo p : cx.peliculas().values()) {
            if (perfil.infantil() && !p.aptaParaNinos()) continue;
            if (condicion.test(p)) r.add(p);
        }
        return OrdenRecursivo.ordenar(r, (a, b) -> Double.compare(b.promedio(), a.promedio()));
    }

    private List<Titulo> deIds(Contexto cx, Set<Integer> ids, Perfil perfil) {
        List<Titulo> r = new ArrayList<>();
        for (int i : ids) {
            Titulo p = cx.peliculas().get(i);
            if (p != null && (!perfil.infantil() || p.aptaParaNinos())) r.add(p);
        }
        return r;
    }

    private Map<String, Object> fila(String id, String titulo, String detalle, List<?> elementos) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("titulo", titulo);
        m.put("detalle", detalle);
        m.put("peliculas", elementos);
        return m;
    }
}
