package strimex.cuentas;

import com.sun.net.httpserver.HttpExchange;
import java.util.Map;
import strimex.comun.RutasBase;

/** Rutas /api/cuenta: crear cuenta, entrar, salir, ver la sesión y revisar si un usuario está libre. */
public class CuentaRutas extends RutasBase {

    private final CuentaServicio cuentas = new CuentaServicio();

    @Override
    protected void atender(HttpExchange ex, String ruta) throws Exception {
        switch (ruta) {
            case "/crear" -> {
                exigirMetodo(ex, "POST");
                Map<String, Object> d = leerJson(ex);
                Cliente c = cuentas.crearCuenta(texto(d, "usuario"), texto(d, "clave"), texto(d, "clave2"));
                abrirSesion(ex, c);
                ok(ex, "usuario", c, "mensaje", "Cuenta creada. Ahora arma tu primer perfil.");
            }
            case "/entrar" -> {
                exigirMetodo(ex, "POST");
                Map<String, Object> d = leerJson(ex);
                Cliente c = cuentas.iniciarSesion(texto(d, "usuario"), texto(d, "clave"));
                abrirSesion(ex, c);
                ok(ex, "usuario", c);
            }
            case "/salir" -> {
                exigirMetodo(ex, "POST");
                GestorSesiones.cerrar(token(ex));
                ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
                ok(ex, "mensaje", "Sesión cerrada.");
            }
            case "/sesion" -> {
                Sesion s = GestorSesiones.buscar(token(ex));
                if (s == null) ok(ex, "conectado", false);
                else ok(ex, "conectado", true, "usuario", cuentas.obtener(s.getUsuarioId()), "perfilId", s.getPerfilId());
            }
            case "/libre" -> ok(ex, "disponible", cuentas.usuarioLibre(parametros(ex).getOrDefault("valor", "")));
            default -> throw rutaDesconocida(ruta);
        }
    }

    private void abrirSesion(HttpExchange ex, Cliente c) {
        String token = GestorSesiones.abrir(c.id());
        ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=" + token + "; Path=/; HttpOnly; SameSite=Lax");
    }

    private static String texto(Map<String, Object> d, String clave) {
        Object v = d.get(clave);
        return v == null ? "" : String.valueOf(v);
    }
}
