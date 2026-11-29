package com.example.demo.dto;

import java.util.List;

public record CreadorRelacionadoExterno(String fuente, String id, String nombre, String foto,
        List<String> generosCompartidos, List<SearchResultDTO> proyectosCompartidos) {
}