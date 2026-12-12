package com.example.demo.dto;

// progreso = porcentaje (0-100) recorrido dentro del nivel actual.
public record NivelResponse(int nivel, long puntos, long puntosNivelActual, long puntosSiguienteNivel,
		int progreso) {
}