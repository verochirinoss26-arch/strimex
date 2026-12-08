package strimex.comun;


import java.util.regex.Pattern;

/**
 * Reglas de cada dato del formulario. Son las mismas que revisa la página
 * mientras se escribe, pero aquí se vuelven a revisar porque nunca se debe
 * confiar solo en el navegador.
 */
public final class Validador {

    private static final Pattern USUARIO = Pattern.compile("^[A-Za-z0-9]{4,20}$");
    private static final Pattern CLAVE = Pattern.compile("^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[^A-Za-z0-9\\s])\\S{8,20}$");
    private static final Pattern PERFIL = Pattern.compile("^[A-Za-z0-9ÁÉÍÓÚáéíóúÑñ]{2,15}$");

    private Validador() {}

    public static String usuario(String v) {
        v = recortar(v);
        if (!USUARIO.matcher(v).matches())
            throw new ErrorUsuario("El usuario lleva de 4 a 20 letras o números, sin espacios ni símbolos.", "usuario");
        return v;
    }

    public static String clave(String v) {
        v = v == null ? "" : v;
        if (!CLAVE.matcher(v).matches())
            throw new ErrorUsuario("La contraseña lleva de 8 a 20 caracteres, sin espacios, con al menos una letra, un número y un símbolo (por ejemplo ! @ # . _ -).", "clave");
        return v;
    }

    public static String nombrePerfil(String v) {
        v = recortar(v);
        if (!PERFIL.matcher(v).matches())
            throw new ErrorUsuario("El nombre del perfil lleva de 2 a 15 letras o números, sin espacios.", "nombre");
        return v;
    }

    public static String comentario(String v) {
        v = recortar(v);
        if (v.length() < 10) throw new ErrorUsuario("El comentario es muy corto: escribe al menos 10 letras.", "texto");
        if (v.length() > 300) throw new ErrorUsuario("El comentario es muy largo: máximo 300 letras.", "texto");
        return v;
    }

    public static int deUnoACinco(Object v, String campo, String nombre) {
        int n;
        try {
            n = (int) Double.parseDouble(String.valueOf(v));
        } catch (NumberFormatException e) {
            throw new ErrorUsuario("Falta elegir " + nombre + ".", campo);
        }
        if (n < 1 || n > 5) throw new ErrorUsuario("Elige " + nombre + " de 1 a 5.", campo);
        return n;
    }

    private static String recortar(String v) {
        return v == null ? "" : v.trim();
    }
}
