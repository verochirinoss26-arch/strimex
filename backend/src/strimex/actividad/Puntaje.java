package strimex.actividad;


/** Una calificación de 1 a 5 estrellas que un perfil dio a una película. */
public record Puntaje(int perfilId, int peliculaId, int estrellas) {}
