package com.example.demo.dto;

import java.util.List;

// Creador relacionado: comparte géneros con otro creador.
// proyectosCompartidos = sus obras que tienen alguno de esos géneros.
public record CreadorRelacionadoResponse(
        Long id,
        String nombre,
        String foto,
        List<String> generosCompartidos,
        List<SearchResultDTO> proyectosCompartidos) {
}