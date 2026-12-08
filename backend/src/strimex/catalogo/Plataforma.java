package strimex.catalogo;

import strimex.comun.ConvertibleAJson;
import strimex.comun.Json;

import java.util.Map;

public record Plataforma(int id, String nombre, String enlace, String color) implements ConvertibleAJson {
    @Override
    public Map<String, Object> aMapa() {
        return Json.objeto("id", id, "nombre", nombre, "enlace", enlace, "color", color);
    }
}
