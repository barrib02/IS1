package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.CreadorRelacionadoResponse;
import com.example.demo.dto.CreadorResponse;
import com.example.demo.service.CreadorService;

@RestController
public class CreadorController {

    private final CreadorService creadorService;

    public CreadorController(CreadorService creadorService) {
        this.creadorService = creadorService;
    }

    @GetMapping("/creador/{id}")
    public ResponseEntity<CreadorResponse> obtenerCreador(@PathVariable Long id) {
        return ResponseEntity.ok(creadorService.obtenerFicha(id));
    }

    // H3.3 - Creadores relacionados por géneros.
    @GetMapping("/creador/{id}/relacionados")
    public List<CreadorRelacionadoResponse> relacionados(@PathVariable Long id) {
        return creadorService.obtenerRelacionados(id);
    }

    // Creador inexistente -> 404 (antes daba 500).
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String noEncontrado(IllegalArgumentException error) {
        return error.getMessage();
    }
}