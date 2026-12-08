package strimex.cuentas;

import java.sql.SQLException;
import java.util.Map;
import strimex.comun.ErrorUsuario;
import strimex.comun.Validador;

/** Crear cuenta e iniciar sesión con usuario y contraseña. */
public class CuentaServicio {

    /** Fallos seguidos permitidos antes de bloquear. */
    public static final int FALLOS_PERMITIDOS = 3;
    /** Duración de cada bloqueo seguido: 30 s, 1 min, 5 min y desde ahí 15 min. */
    private static final int[] ESPERAS = {30, 60, 300, 900};

    private final ClienteRepositorio clientes = new ClienteRepositorio();

    public Cliente crearCuenta(String usuario, String contrasena, String repetida) throws SQLException {
        usuario = Validador.usuario(usuario);
        contrasena = Validador.clave(contrasena);
        if (!contrasena.equals(repetida))
            throw new ErrorUsuario("Las dos contraseñas no son iguales.", "clave2");
        if (clientes.existeUsuario(usuario))
            throw new ErrorUsuario("Ese usuario ya existe. Prueba con otro, por ejemplo " + usuario + "1.", "usuario", 409);
        int id = clientes.insertar(usuario, Cifrado.cifrar(contrasena));
        return new Cliente(id, usuario);
    }

    public boolean usuarioLibre(String usuario) throws SQLException {
        return !clientes.existeUsuario(usuario.trim());
    }

    public Cliente iniciarSesion(String usuario, String contrasena) throws SQLException {
        if (usuario == null || usuario.isBlank()) throw new ErrorUsuario("Escribe tu usuario.", "usuario");
        if (contrasena == null || contrasena.isBlank()) throw new ErrorUsuario("Escribe tu contraseña.", "clave");
        ClienteRepositorio.Acceso a = clientes.buscarAcceso(usuario.trim());
        if (a == null)
            throw new ErrorUsuario("No hay ninguna cuenta con ese usuario. Revisa cómo lo escribiste o crea una cuenta.", "usuario", 401);
        int id = a.cliente().id();
        if (a.segundosBloqueo() > 0) throw bloqueo(a.segundosBloqueo());
        if (!Cifrado.coincide(contrasena, a.contrasenaCifrada())) {
            int fallos = a.fallos() + 1;
            if (fallos >= FALLOS_PERMITIDOS) {
                int espera = ESPERAS[Math.min(a.bloqueos(), ESPERAS.length - 1)];
                clientes.anotarFallo(id, 0, a.bloqueos() + 1, espera);
                throw bloqueo(espera);
            }
            clientes.anotarFallo(id, fallos, a.bloqueos(), 0);
            int quedan = FALLOS_PERMITIDOS - fallos;
            throw new ErrorUsuario("Contraseña incorrecta. " + (quedan == 1 ? "Te queda 1 intento." : "Te quedan " + quedan + " intentos."),
                    "clave", 401, Map.of("intentosQuedan", quedan));
        }
        if (a.fallos() > 0 || a.bloqueos() > 0) clientes.reiniciarFallos(id);
        return a.cliente();
    }

    public Cliente obtener(int id) throws SQLException {
        return clientes.obtener(id);
    }

    private static ErrorUsuario bloqueo(long segundos) {
        String tiempo = segundos < 60 ? segundos + " segundos" : ((segundos + 59) / 60 == 1 ? "1 minuto" : (segundos + 59) / 60 + " minutos");
        return new ErrorUsuario("Fallaste " + FALLOS_PERMITIDOS + " veces seguidas. La cuenta queda en pausa " + tiempo + ".",
                "clave", 429, Map.of("bloqueado", true, "segundos", segundos, "intentosQuedan", 0));
    }
}
