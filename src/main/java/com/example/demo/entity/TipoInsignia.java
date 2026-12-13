package com.example.demo.entity;

// Definición de las insignias (14). Premian los primeros pasos y los hitos pequeños (como mucho 5 unidades)
// para descubrir la aplicación. Los logros (TipoLogro) miden otras cosas: variedad, constancia,
// aportación a la comunidad y reconocimiento de otros usuarios.
public enum TipoInsignia {

	PRIMERA_VALORACION("Primera valoración", "Valora una obra por primera vez.", "⭐", Metrica.VALORACIONES, 1),
	CRITICO("Crítico", "Valora 5 obras.", "🌟", Metrica.VALORACIONES, 5),
	PRIMERA_RESENA("Primera reseña", "Escribe tu primera reseña.", "📝", Metrica.RESENAS, 1),
	ESCRITOR("Escritor", "Escribe 3 reseñas.", "✍️", Metrica.RESENAS, 3),
	PRIMERA_COMPLETADA("Misión cumplida", "Completa tu primera obra.", "✅", Metrica.COMPLETADAS, 1),
	CONSTANTE("Constante", "Completa 5 obras.", "🏆", Metrica.COMPLETADAS, 5),
	LECTOR("Lector", "Completa tu primer libro.", "📚", Metrica.LIBROS, 1),
	CINEFILO("Cinéfilo", "Completa tu primera película.", "🎬", Metrica.PELICULAS, 1),
	SERIEFILO("Seriéfilo", "Completa tu primera serie.", "📺", Metrica.SERIES, 1),
	JUGADOR("Jugador", "Completa tu primer videojuego.", "🎮", Metrica.VIDEOJUEGOS, 1),
	COLECCIONISTA("Coleccionista", "Fija tu primera obra favorita.", "❤️", Metrica.FAVORITOS, 1),
	ORGANIZADO("Organizado", "Crea tu primera lista.", "📂", Metrica.LISTAS, 1),
	CONVERSADOR("Conversador", "Comenta una reseña.", "💬", Metrica.COMENTARIOS, 1),
	SOCIABLE("Sociable", "Sigue a tu primer usuario.", "🤝", Metrica.SEGUIDOS, 1);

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