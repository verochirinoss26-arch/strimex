package strimex.comun;

import java.nio.file.Path;

/** Carpeta principal de Strimex (la que tiene backend, frontend y base_datos). */
public final class Carpeta {

    private static final Path BASE = Path.of(System.getProperty("strimex.carpeta", ".")).toAbsolutePath().normalize();

    private Carpeta() {}

    public static Path ruta(String... partes) {
        Path p = BASE;
        for (String parte : partes) p = p.resolve(parte);
        return p;
    }
}
