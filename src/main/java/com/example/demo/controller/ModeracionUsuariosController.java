package com.example.demo.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.example.demo.dto.SancionResponse;
import com.example.demo.entity.Usuario;
import com.example.demo.service.ModeracionUsuariosService;

@RestController
@RequestMapping("/api/moderacion/usuarios")
public class ModeracionUsuariosController {

    private final ModeracionUsuariosService service;

    public ModeracionUsuariosController(
            ModeracionUsuariosService service) {

        this.service = service;
    }

    @PutMapping("/{id}/suspender")
    public void suspender(
            @PathVariable Long id) {

        service.suspender(
                id,
                0L,
                "Suspensión manual");
    }

    @PutMapping("/{id}/restaurar")
    public void restaurar(
            @PathVariable Long id) {

        service.restaurar(
                id,
                0L,
                "Cuenta restaurada");
    }

    @GetMapping("/{id}/historial")
    public List<SancionResponse>
    historial(
            @PathVariable Long id) {

        return service.historial(id);
    }
    
    @GetMapping
    public List<Usuario> listar() {

        return service.listarUsuarios();
    }
    
    @GetMapping("/historial")

    public List<SancionResponse>
    historialCompleto() {

        return service.historialCompleto();
    }
    
}