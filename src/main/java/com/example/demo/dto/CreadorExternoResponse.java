package com.example.demo.dto;

import java.util.List;

public record CreadorExternoResponse(String fuente, String id, String nombre, String foto, String biografia,
        List<SearchResultDTO> obras, List<CreadorRelacionadoExterno> relacionados) {
}