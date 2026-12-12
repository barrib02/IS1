package com.example.demo.entity;

// Definición de los logros (objetivos grandes, más difíciles que las insignias).
public enum TipoLogro {

	CRITICO_EXPERTO("Crítico experto", "Valora 50 obras.", "🎖️", Metrica.VALORACIONES, 50),
	ESCRITOR_PROLIFICO("Escritor prolífico", "Escribe 25 reseñas.", "📖", Metrica.RESENAS, 25),
	MARATONIANO("Maratoniano", "Completa 25 obras.", "🏅", Metrica.COMPLETADAS, 25),
	BIBLIOFILO("Bibliófilo", "Lee 15 libros.", "📚", Metrica.LIBROS, 15),
	CINEASTA("Cinéfilo de oro", "Ve 15 películas.", "🎞️", Metrica.PELICULAS, 15),
	SERIEFILO_ORO("Seriéfilo de oro", "Completa 10 series.", "📺", Metrica.SERIES, 10),
	JUGADOR_ORO("Jugador de oro", "Completa 10 videojuegos.", "🕹️", Metrica.VIDEOJUEGOS, 10),
	CURADOR("Curador", "Crea 10 listas.", "🗂️", Metrica.LISTAS, 10),
	INFLUYENTE("Influyente", "Consigue 10 seguidores.", "🌟", Metrica.SEGUIDORES, 10),
	CONVERSACION_ANIMADA("Conversación animada", "Escribe 25 comentarios.", "💬", Metrica.COMENTARIOS, 25),
	ESTANTERIA_LLENA("Estantería llena", "Ocupa los 20 huecos de favoritos.", "❤️", Metrica.FAVORITOS, 20),
	VETERANO("Veterano", "Alcanza el nivel 5.", "🛡️", Metrica.NIVEL, 5),
	CAZAINSIGNIAS("Cazainsignias", "Consigue 10 insignias.", "🏆", Metrica.INSIGNIAS, 10);

	// Qué se cuenta para conseguir cada logro.
	public enum Metrica {
		VALORACIONES, RESENAS, COMPLETADAS, LIBROS, PELICULAS, SERIES, VIDEOJUEGOS, LISTAS, SEGUIDORES, COMENTARIOS,
		FAVORITOS, NIVEL, INSIGNIAS
	}

	private final String nombre;
	private final String descripcion;
	private final String icono;
	private final Metrica metrica;
	private final long meta;

	TipoLogro(String nombre, String descripcion, String icono, Metrica metrica, long meta) {
		this.nombre = nombre;
		this.descripcion = descripcion;
		this.icono = icono;
		this.metrica = metrica;
		this.meta = meta;
	}

	public String getNombre() { return nombre; }
	public String getDescripcion() { return descripcion; }
	public String getIcono() { return icono; }
	public Metrica getMetrica() { return metrica; }
	public long getMeta() { return meta; }
}