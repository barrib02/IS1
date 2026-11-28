package com.example.demo.dto;

public record ValoracionPublicaResponse(Long valoracionId, Long resenaId, Long usuarioId, String autor,
		Integer puntuacion, String texto, long likes) {
}