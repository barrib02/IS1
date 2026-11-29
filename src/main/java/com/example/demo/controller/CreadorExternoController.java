package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.CreadorExternoResponse;
import com.example.demo.dto.CreadorRefDTO;
import com.example.demo.entity.TipoObra;
import com.example.demo.service.CreadoresExternosService;

@RestController
@RequestMapping("/api/creadores/externos")
public class CreadorExternoController {

    private final CreadoresExternosService service;

    public CreadorExternoController(CreadoresExternosService service) {
        this.service = service;
    }

    // Creadores (director, autor, desarrollador...) de una obra externa.
    @GetMapping("/de-obra")
    public List<CreadorRefDTO> deObra(@RequestParam String fuenteApi, @RequestParam String idExterno,
            @RequestParam TipoObra tipo) {
        return service.deObra(fuenteApi, idExterno, tipo);
    }

    // Ficha de un creador externo: sus obras y los creadores relacionados por géneros.
    @GetMapping("/ficha")
    public CreadorExternoResponse ficha(@RequestParam String fuente, @RequestParam String id) {
        return service.ficha(fuente, id);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String noEncontrado(IllegalArgumentException error) {
        return error.getMessage();
    }
}