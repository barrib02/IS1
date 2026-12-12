package com.example.demo.entity;

// Acciones que dan puntos de experiencia. Cada una se concede UNA sola vez por referencia
// (por obra, o por lista) para que no se pueda farmear repitiendo la acción.
public enum AccionPuntos {

	ESTADO(2, "Cambiar el estado de una obra"),
	VALORACION(5, "Valorar una obra"),
	RESENA(15, "Escribir una reseña"),
	LISTA(10, "Crear una lista"),
	COMPLETADA(20, "Completar una obra");

	private final int puntos;
	private final String descripcion;

	AccionPuntos(int puntos, String descripcion) {
		this.puntos = puntos;
		this.descripcion = descripcion;
	}

	public int getPuntos() {
		return puntos;
	}

	public String getDescripcion() {
		return descripcion;
	}
}