package strimex.recomendador;

import strimex.actividad.Puntaje;
import strimex.catalogo.Titulo;
import strimex.comun.ErrorUsuario;
import strimex.comun.Json;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Prueba «lo último que vio».
 * A cada perfil se le esconden los 3 últimos títulos que puntuó (por fecha). Los modelos
 * aprenden solo con lo anterior y recomiendan 10 títulos que ese perfil aún no tiene.
 * Se cuenta en cuántos perfiles aparece entre esos 10 al menos uno de los escondidos que
 * le gustaron (4 o 5 estrellas). Es como preguntar: ¿adivina lo próximo que va a disfrutar?
 */
public class PruebaUltimos {

    public static final int ESCONDIDOS = 3;
    public static final int TOP = 10;
    /** Un perfil necesita al menos esta cantidad de puntajes para entrar en la prueba. */
    public static final int MINIMO = 8;

    public static final String AZAR = "Al azar (referencia)";
    public static final String POPULAR = "Sistema actual (más populares)";
    public static final String COLABORATIVO = "Colaborativo por usuarios";
    public static final String POR_ITEMS = "Colaborativo por películas";
    public static final String CONTENIDO = "Análisis de contenido";
    public static final String ARBOL = "Árbol de decisión";
    public static final String FACTORIZACION = "Factorización de matrices";
    public static final String MEZCLA_SIMPLE = "Híbrido anterior (pesos fijos)";
    public static final String MEZCLA_FINAL = "Híbrido mejorado (pesos aprendidos)";

    private interface Puntuador {
        double valor(int perfilId, Titulo p);
    }

    /**
     * @param calificaciones todas las calificaciones ordenadas de la más antigua a la más nueva
     */
    public Map<String, Object> ejecutar(Map<Integer, Titulo> peliculas, List<Puntaje> calificaciones,
                                        Map<Integer, Set<String>> gustos, Map<Integer, Map<Integer, Integer>> minutos,
                                        Map<Long, String> comentarios) {
        long inicio = System.nanoTime();
        Map<Integer, List<Puntaje>> porPerfil = new LinkedHashMap<>();
        for (Puntaje c : calificaciones) porPerfil.computeIfAbsent(c.perfilId(), x -> new ArrayList<>()).add(c);

        // Se separan los 3 últimos de cada perfil que tenga suficientes puntajes.
        List<Puntaje> entrenamiento = new ArrayList<>();
        Map<Integer, List<Puntaje>> escondidosDe = new LinkedHashMap<>();
        Set<Long> escondidos = new HashSet<>();
        for (Map.Entry<Integer, List<Puntaje>> e : porPerfil.entrySet()) {
            List<Puntaje> lista = e.getValue();
            if (lista.size() < MINIMO) { entrenamiento.addAll(lista); continue; }
            int corte = lista.size() - ESCONDIDOS;
            entrenamiento.addAll(lista.subList(0, corte));
            List<Puntaje> ultimos = lista.subList(corte, lista.size());
            escondidosDe.put(e.getKey(), ultimos);
            for (Puntaje c : ultimos) escondidos.add(Senal.par(c.perfilId(), c.peliculaId()));
        }

        DatosEntrenamiento datos = new DatosEntrenamiento(peliculas,
                CombinadorSenales.combinar(peliculas, entrenamiento, minutos, comentarios, escondidos), gustos);
        RecomendadorHibrido hibrido = new RecomendadorHibrido(datos, 7).aprenderPesos();

        Random azar = new Random(2026);
        Map<String, Puntuador> ideas = new LinkedHashMap<>();
        ideas.put(AZAR, (u, p) -> azar.nextDouble());
        ideas.put(POPULAR, (u, p) -> hibrido.popular().predecir(p.id()));
        ideas.put(COLABORATIVO, (u, p) -> sinVacio(hibrido.colaborativo().predecir(u, p.id()), datos.promedioDe(u)));
        ideas.put(POR_ITEMS, (u, p) -> sinVacio(hibrido.porItems().predecir(u, p.id()), datos.promedioDe(u)));
        ideas.put(CONTENIDO, (u, p) -> hibrido.contenido().predecir(u, p));
        ideas.put(ARBOL, (u, p) -> hibrido.arbolDe(u).predecir(Caracteristicas.de(p)));
        ideas.put(FACTORIZACION, (u, p) -> hibrido.factorizacion().predecir(u, p.id()));
        ideas.put(MEZCLA_SIMPLE, hibrido::predecirEstrellasPesosFijos);
        ideas.put(MEZCLA_FINAL, hibrido::predecirEstrellas);

        List<Map<String, Object>> resultados = new ArrayList<>();
        int evaluados = 0;
        for (Map.Entry<String, Puntuador> idea : ideas.entrySet()) {
            int conAcierto = 0, aciertos = 0, gustados = 0;
            evaluados = 0;
            for (Map.Entry<Integer, List<Puntaje>> e : escondidosDe.entrySet()) {
                int perfil = e.getKey();
                Set<Integer> leGustaron = new HashSet<>();
                for (Puntaje c : e.getValue()) if (c.estrellas() >= 4) leGustaron.add(c.peliculaId());
                if (leGustaron.isEmpty()) continue;
                evaluados++;
                gustados += leGustaron.size();
                int encontrados = 0;
                for (int id : mejores(perfil, peliculas, datos, idea.getValue())) if (leGustaron.contains(id)) encontrados++;
                aciertos += encontrados;
                if (encontrados > 0) conAcierto++;
            }
            resultados.add(Json.objeto("nombre", idea.getKey(), "perfilesConAcierto", conAcierto,
                    "aciertos", aciertos, "gustadosEscondidos", gustados));
        }
        double segundos = (System.nanoTime() - inicio) / 1e9;
        return Json.objeto("metodos", resultados, "perfilesEvaluados", evaluados, "escondidos", ESCONDIDOS, "top", TOP,
                "calificaciones", calificaciones.size(), "perfiles", porPerfil.size(), "peliculas", peliculas.size(),
                "segundos", Math.round(segundos * 100) / 100.0);
    }

    /** Los 10 títulos mejor puntuados que el perfil todavía no tiene en lo que aprendió. */
    private static List<Integer> mejores(int perfil, Map<Integer, Titulo> peliculas, DatosEntrenamiento datos, Puntuador idea) {
        Set<Integer> yaTiene = datos.valoresDe(perfil).keySet();
        List<double[]> lista = new ArrayList<>();
        for (Titulo p : peliculas.values()) {
            if (!yaTiene.contains(p.id())) lista.add(new double[]{idea.valor(perfil, p), p.id()});
        }
        List<double[]> orden = OrdenRecursivo.ordenar(lista, (a, b) -> Double.compare(b[0], a[0]));
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < Math.min(TOP, orden.size()); i++) ids.add((int) orden.get(i)[1]);
        return ids;
    }

    private static double sinVacio(double v, double respaldo) {
        return Double.isNaN(v) ? respaldo : v;
    }

    /**
     * Prueba en vivo: esconde 3 favoritos del perfil (elegidos según la vuelta), vuelve a
     * entrenar sin ellos y devuelve sus 10 recomendaciones marcando las que encontró.
     */
    public Map<String, Object> enVivo(int perfilId, int vuelta, Map<Integer, Titulo> peliculas, List<Puntaje> calificaciones,
                                      Map<Integer, Set<String>> gustos, Map<Integer, Map<Integer, Integer>> minutos,
                                      Map<Long, String> comentarios, Map<Integer, String> nombres) {
        List<Puntaje> favoritos = new ArrayList<>();
        for (Puntaje c : calificaciones) if (c.perfilId() == perfilId && c.estrellas() >= 4) favoritos.add(c);
        if (favoritos.size() < ESCONDIDOS + 3) {
            throw new ErrorUsuario("Este perfil tiene pocos favoritos para la prueba. Elige otro.");
        }
        Collections.shuffle(favoritos, new Random(perfilId * 1000L + vuelta));
        List<Puntaje> ocultos = favoritos.subList(0, ESCONDIDOS);
        Set<Long> escondidos = new HashSet<>();
        for (Puntaje c : ocultos) escondidos.add(Senal.par(c.perfilId(), c.peliculaId()));
        List<Puntaje> resto = new ArrayList<>();
        for (Puntaje c : calificaciones) if (!escondidos.contains(Senal.par(c.perfilId(), c.peliculaId()))) resto.add(c);

        long inicio = System.nanoTime();
        DatosEntrenamiento datos = new DatosEntrenamiento(peliculas,
                CombinadorSenales.combinar(peliculas, resto, minutos, comentarios, escondidos), gustos);
        RecomendadorHibrido hibrido = new RecomendadorHibrido(datos, 7).aprenderPesos();
        List<Recomendacion> top = hibrido.recomendar(perfilId, peliculas.values(), new HashSet<>(datos.valoresDe(perfilId).keySet()),
                false, TOP, nombres);
        double segundos = (System.nanoTime() - inicio) / 1e9;

        Set<Integer> idsOcultos = new HashSet<>();
        List<Titulo> listaOcultos = new ArrayList<>();
        for (Puntaje c : ocultos) { idsOcultos.add(c.peliculaId()); listaOcultos.add(peliculas.get(c.peliculaId())); }
        List<Map<String, Object>> filas = new ArrayList<>();
        int encontradas = 0;
        for (int i = 0; i < top.size(); i++) {
            Titulo p = top.get(i).pelicula();
            boolean esta = idsOcultos.contains(p.id());
            if (esta) encontradas++;
            filas.add(Json.objeto("puesto", i + 1, "titulo", p, "encontrada", esta));
        }
        Map<String, Object> r = new HashMap<>();
        r.put("escondidas", listaOcultos);
        r.put("top", filas);
        r.put("encontradas", encontradas);
        r.put("segundos", Math.round(segundos * 100) / 100.0);
        return r;
    }
}
