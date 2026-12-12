package com.example.demo.dto;

import java.time.LocalDateTime;

// progreso nunca supera a meta (para pintar "12 / 50").
public record LogroResponse(String codigo, String nombre, String descripcion, String icono, boolean conseguido,
		LocalDateTime fecha, long progreso, long meta) {
}
