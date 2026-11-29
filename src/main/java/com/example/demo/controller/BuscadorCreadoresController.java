package com.example.demo.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.CreadorRefDTO;
import com.example.demo.service.BuscadorCreadoresService;

@RestController
@RequestMapping("/api/creadores")
public class BuscadorCreadoresController {

    private final BuscadorCreadoresService service;

    public BuscadorCreadoresController(BuscadorCreadoresService service) {
        this.service = service;
    }

    // Buscador de creadores. Público.
    @GetMapping("/buscar")
    public List<CreadorRefDTO> buscar(@RequestParam String texto) {
        return service.buscar(texto);
    }
}