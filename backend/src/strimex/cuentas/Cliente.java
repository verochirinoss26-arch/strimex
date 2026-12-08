package strimex.cuentas;

import java.util.Map;
import strimex.comun.ConvertibleAJson;
import strimex.comun.Json;

/** Cuenta de una persona: solo usuario (la contraseña cifrada se queda en la base). */
public record Cliente(int id, String usuario) implements ConvertibleAJson {
    @Override
    public Map<String, Object> aMapa() {
        return Json.objeto("id", id, "usuario", usuario);
    }
}
