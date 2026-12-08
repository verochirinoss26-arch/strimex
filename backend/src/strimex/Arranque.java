package strimex;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import strimex.actividad.ActividadRutas;
import strimex.catalogo.CatalogoRutas;
import strimex.comun.ArchivosRutas;
import strimex.comun.Conexion;
import strimex.comun.PrepararBase;
import strimex.cuentas.CuentaRutas;
import strimex.perfiles.PerfilRutas;
import strimex.recomendador.RecomendacionRutas;
import strimex.recomendador.RecomendacionServicio;

/** Punto de partida: prepara la base, abre el servidor web y entrena el recomendador. */
public class Arranque {

    public static void main(String[] args) throws Exception {
        int puerto = Integer.parseInt(Conexion.propiedad("puerto", "8120"));
        PrepararBase.preparar();

        HttpServer servidor = HttpServer.create(new InetSocketAddress(
                System.getenv("PORT") == null ? "127.0.0.1" : "0.0.0.0", puerto), 200);
        servidor.createContext("/api/cuenta", new CuentaRutas());
        servidor.createContext("/api/perfiles", new PerfilRutas());
        servidor.createContext("/api/peliculas", new CatalogoRutas());
        servidor.createContext("/api/interaccion", new ActividadRutas());
        servidor.createContext("/api/recomendaciones", new RecomendacionRutas());
        servidor.createContext("/", new ArchivosRutas());
        servidor.setExecutor(Executors.newFixedThreadPool(16));
        servidor.start();

        try (var c = Conexion.abrir()) {
            System.out.println(Conexion.POSTGRES ? "PostgreSQL (Neon) conectado." : "MySQL conectado.");
        } catch (Exception e) {
            System.out.println("AVISO: MySQL no responde (" + e.getMessage() + ").");
            System.out.println("Enciende el servicio MySQL84 y revisa backend/configuracion/conexion.properties.");
        }
        System.out.println("Strimex abierto en http://localhost:" + puerto);
        System.out.println("Para cerrar, cierra esta ventana o presiona Ctrl + C.");

        // El recomendador se entrena en segundo plano mientras la persona inicia sesión.
        Thread entrenar = new Thread(() -> {
            try {
                long inicio = System.currentTimeMillis();
                new RecomendacionServicio().precalentar();
                System.out.println("Recomendador listo en " + (System.currentTimeMillis() - inicio) + " ms.");
            } catch (Exception e) {
                System.out.println("El recomendador se entrenará en la primera visita: " + e.getMessage());
            }
        }, "entrenar-recomendador");
        entrenar.setDaemon(true);
        entrenar.start();
    }
}
