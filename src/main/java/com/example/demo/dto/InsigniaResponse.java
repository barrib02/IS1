package com.example.demo.dto;

import java.time.LocalDateTime;

public record InsigniaResponse(String codigo, String nombre, String descripcion, String icono, boolean conseguida,
		LocalDateTime fecha) {
}