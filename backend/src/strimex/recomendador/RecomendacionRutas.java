package strimex.recomendador;

import strimex.actividad.ActividadServicio;
import strimex.comun.RutasBase;
import strimex.perfiles.Perfil;

import com.sun.net.httpserver.HttpExchange;
import java.util.Map;

/** Rutas /api/recomendaciones: inicio personalizado, Mi rincón y pruebas de Arbolito. */
public class RecomendacionRutas extends RutasBase {

    private final RecomendacionServicio recomendaciones = new RecomendacionServicio();
    private final ActividadServicio interacciones = new ActividadServicio();

    @Override
    protected void atender(HttpExchange ex, String ruta) throws Exception {
        Perfil perfil = perfilActual(ex);
        switch (ruta) {
            case "/inicio" -> {
                Map<String, Object> r = recomendaciones.inicio(perfil);
                r.put("perfil", perfil);
                r.put("ok", true);
                responder(ex, 200, r);
            }
            case "/mis-gustos" -> {
                Map<String, Object> r = recomendaciones.misGustos(perfil);
                r.put("perfil", perfil);
                r.put("ok", true);
                responder(ex, 200, r);
            }
            case "/explorar" -> {
                Map<String, String> q = parametros(ex);
                ok(ex, "explorar", recomendaciones.explorar(perfil, q.get("tipo"), q.get("genero")));
            }
            case "/categorias" -> ok(ex, "categorias", recomendaciones.categorias(perfil));
            case "/metricas" -> {
                boolean recalcular = "1".equals(parametros(ex).get("recalcular"));
                Map<String, Object> r = new java.util.LinkedHashMap<>(recomendaciones.metricas(recalcular));
                r.put("encuesta", interacciones.resumenEncuestas());
                r.put("ok", true);
                responder(ex, 200, r);
            }
            case "/prueba-perfiles" -> ok(ex, "perfiles", recomendaciones.perfilesParaPrueba(perfil));
            case "/en-vivo" -> {
                Map<String, String> q = parametros(ex);
                Map<String, Object> r = new java.util.LinkedHashMap<>(recomendaciones.enVivo(
                        entero(q.get("perfil"), "perfil"), entero(q.getOrDefault("vuelta", "0"), "vuelta")));
                r.put("ok", true);
                responder(ex, 200, r);
            }
            default -> throw rutaDesconocida(ruta);
        }
    }
}
