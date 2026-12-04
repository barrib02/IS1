package com.example.demo.dto;

import java.time.LocalDateTime;

public record ReporteResponse(Long id, String tipoContenido, Long contenidoId, Long obraId, String motivo,
		String detalle, String estado, String reportadoPor, String autorContenido, String textoContenido,
		LocalDateTime fecha, String nota) {
}