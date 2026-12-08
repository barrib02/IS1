package com.example.demo.entity;

// Definición de las insignias y sus requisitos (14 insignias).
public enum TipoInsignia {

	PRIMERA_VALORACION("Primera valoración", "Valora una obra por primera vez.", "⭐", Metrica.VALORACIONES, 1),
	CRITICO("Crítico", "Valora 10 obras.", "🌟", Metrica.VALORACIONES, 10),
	PRIMERA_RESENA("Primera reseña", "Escribe tu primera reseña.", "📝", Metrica.RESENAS, 1),
	ESCRITOR("Escritor", "Escribe 5 reseñas.", "✍️", Metrica.RESENAS, 5),
	PRIMERA_COMPLETADA("Misión cumplida", "Completa tu primera obra.", "✅", Metrica.COMPLETADAS, 1),
	CONSTANTE("Constante", "Completa 10 obras.", "🏆", Metrica.COMPLETADAS, 10),
	LECTOR("Lector", "Lee 5 libros.", "📚", Metrica.LIBROS, 5),
	CINEFILO("Cinéfilo", "Ve 5 películas.", "🎬", Metrica.PELICULAS, 5),
	SERIEFILO("Seriéfilo", "Completa 3 series.", "📺", Metrica.SERIES, 3),
	JUGADOR("Jugador", "Completa 3 videojuegos.", "🎮", Metrica.VIDEOJUEGOS, 3),
	COLECCIONISTA("Coleccionista", "Fija 5 obras como favoritas.", "❤️", Metrica.FAVORITOS, 5),
	ORGANIZADO("Organizado", "Crea tu primera lista.", "📂", Metrica.LISTAS, 1),
	CONVERSADOR("Conversador", "Comenta una reseña.", "💬", Metrica.COMENTARIOS, 1),
	SOCIABLE("Sociable", "Sigue a 3 usuarios.", "🤝", Metrica.SEGUIDOS, 3);

	// Qué se cuenta para conseguir cada insignia.
	public enum Metrica {
		VALORACIONES, RESENAS, COMPLETADAS, LIBROS, PELICULAS, SERIES, VIDEOJUEGOS, FAVORITOS, LISTAS, COMENTARIOS,
		SEGUIDOS
	}

	private final String nombre;
	private final String descripcion;
	private final String icono;
	private final Metrica metrica;
	private final long meta;

	TipoInsignia(String nombre, String descripcion, String icono, Metrica metrica, long meta) {
		this.nombre = nombre;
		this.descripcion = descripcion;
		this.icono = icono;
		this.metrica = metrica;
		this.meta = meta;
	}

	public String getNombre() {
		return nombre;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public String getIcono() {
		return icono;
	}

	public Metrica getMetrica() {
		return metrica;
	}

	public long getMeta() {
		return meta;
	}
}