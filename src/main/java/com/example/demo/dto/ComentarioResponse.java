package com.example.demo.dto;

import java.time.LocalDateTime;

// esMio indica si el comentario es del usuario que consulta (para mostrar editar / eliminar).
public record ComentarioResponse(Long id, Long resenaId, Long usuarioId, String autor, String texto,
		LocalDateTime fecha, boolean editado, boolean esMio) {
}
