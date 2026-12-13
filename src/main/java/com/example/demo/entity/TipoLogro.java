package com.example.demo.entity;

// Definición de los logros. Miden cosas DISTINTAS de las insignias:
// las insignias premian los primeros pasos y las cantidades pequeñas;
// los logros premian la variedad, la constancia, la aportación a la comunidad y el reconocimiento de otros usuarios.
public enum TipoLogro {

	TODOTERRENO("Todoterreno", "Completa al menos una obra de cada tipo: libro, película, serie y videojuego.", "🧭",
			Metrica.TIPOS_COMPLETADOS, 4),
	CONSTANTE_DE_VERDAD("Constancia", "Completa obras en 3 meses distintos.", "📅", Metrica.MESES_ACTIVOS, 3),
	CRITERIO_PROPIO("Criterio propio", "Usa las 5 notas posibles al valorar obras.", "⚖️", Metrica.NOTAS_DISTINTAS, 5),
	COLABORADOR("Colaborador", "Consigue que se validen 3 obras que hayas aportado.", "🤝", Metrica.OBRAS_APORTADAS, 3),
	CURADOR("Curador", "Comparte 3 listas públicas.", "🗂️", Metrica.LISTAS_PUBLICAS, 3),
	BIBLIOTECARIO("Bibliotecario", "Guarda 30 obras en tus listas.", "📚", Metrica.OBRAS_EN_LISTAS, 30),
	POPULAR("Popular", "Recibe 15 «me gusta» en tus valoraciones.", "👍", Metrica.LIKES_RECIBIDOS, 15),
	INFLUYENTE("Influyente", "Consigue 10 seguidores.", "🌟", Metrica.SEGUIDORES, 10),
	VETERANO("Veterano", "Alcanza el nivel 5.", "🛡️", Metrica.NIVEL, 5),
	LEYENDA("Leyenda", "Alcanza el nivel 10.", "👑", Metrica.NIVEL, 10),
	CAZAINSIGNIAS("Cazainsignias", "Consigue 10 insignias.", "🏆", Metrica.INSIGNIAS, 10),
	COMPLETISTA("Completista", "Consigue todas las insignias.", "💎", Metrica.INSIGNIAS, TipoInsignia.values().length);

	// Qué se cuenta para conseguir cada logro.
	public enum Metrica {
		TIPOS_COMPLETADOS, MESES_ACTIVOS, NOTAS_DISTINTAS, OBRAS_APORTADAS, LISTAS_PUBLICAS, OBRAS_EN_LISTAS,
		LIKES_RECIBIDOS, SEGUIDORES, NIVEL, INSIGNIAS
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
