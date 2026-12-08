package strimex.perfiles;

import strimex.comun.ConvertibleAJson;
import strimex.comun.Json;

import java.util.List;
import java.util.Map;

/** Perfil de una cuenta. foto y fondo son rutas dentro de frontend/subidas, o null si no subió foto. */
public record Perfil(int id, int usuarioId, String nombre, String avatar, String color, String foto, String fondo,
                     boolean infantil, String idioma, List<String> gustos) implements ConvertibleAJson {
    @Override
    public Map<String, Object> aMapa() {
        return Json.objeto("id", id, "nombre", nombre, "avatar", avatar, "color", color, "foto", foto, "fondo", fondo,
                "infantil", infantil, "idioma", idioma, "gustos", gustos);
    }
}
