package com.example.demo.dto;

import java.time.LocalDateTime;

public record SancionResponse(
        Long id,
        String motivo,
        boolean suspension,
        LocalDateTime fecha
) {
}