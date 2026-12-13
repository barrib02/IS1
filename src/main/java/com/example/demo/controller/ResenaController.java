
package com.example.demo.controller;

import com.example.demo.entity.Resena;
import com.example.demo.service.ResenaService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.entity.Valoracion;
import com.example.demo.service.PerfilService;
import com.example.demo.service.ValoracionService;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/resenas")
public class ResenaController {

    private final ResenaService resenaService;

    private final PerfilService perfilService;
    private final ValoracionService valoracionService;

    public ResenaController(ResenaService resenaService, PerfilService perfilService,
            ValoracionService valoracionService) {
        this.resenaService = resenaService;
        this.perfilService = perfilService;
        this.valoracionService = valoracionService;
    }

    // Id del usuario autenticado
    private Long usuarioActual(Authentication auth) {
        if (auth == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
        }
        return perfilService.obtenerUsuarioPorEmail(auth.getName()).getId();
    }

    // Solo el autor puede modificar o eliminar su reseña
    private void exigirAutor(Long id, Authentication auth) {
        Long actual = usuarioActual(auth);
        Resena r = resenaService.obtenerResena(id);
        if (r.getUsuarioId() == null || !r.getUsuarioId().equals(actual)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes modificar tus propias reseñas");
        }
    }

    // Crear reseña
    @PostMapping
    public Resena crearResena(@RequestBody Resena resena, Authentication auth) {
        Long actual = usuarioActual(auth);
        if (resena.getValoracionId() != null) {
            Valoracion v = valoracionService.obtenerValoracion(resena.getValoracionId());
            if (v.getUsuarioId() == null || !v.getUsuarioId().equals(actual)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Solo puedes reseñar tus propias valoraciones");
            }
        }
        resena.setUsuarioId(actual);
        return resenaService.crearResena(resena);
    }

    // Editar reseña
    @PutMapping("/{id}")
    public Resena editarResena(
            @PathVariable Long id,
            @RequestBody Resena resena,
            Authentication auth) {

        exigirAutor(id, auth);
        return resenaService.editarResena(
                id, resena.getTexto());
    }

    // Eliminar reseña
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarResena(@PathVariable Long id, Authentication auth) {
        exigirAutor(id, auth);
        resenaService.eliminarResena(id);
    }

    // Gestionar errores de validación
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String manejarError(IllegalArgumentException error) {
        return error.getMessage();
    }
 // Consultar la reseña asociada a una valoración
    @GetMapping("/valoracion/{valoracionId}")
    public ResponseEntity<Resena> obtenerResenaPorValoracion(
            @PathVariable Long valoracionId) {

        Resena resena = resenaService.obtenerResenaPorValoracion(valoracionId);

        if (resena == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(resena);
    }
    
    @GetMapping("/obra/{obraId}/usuario/{usuarioId}")
    public ResponseEntity<Resena> obtenerResenaPorUsuarioYObra(
            @PathVariable Long obraId, 
            @PathVariable Long usuarioId) {
        
        Resena resena = resenaService.obtenerResenaPorUsuarioYObra(usuarioId, obraId);
        if (resena == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(resena);
    }
   
}
