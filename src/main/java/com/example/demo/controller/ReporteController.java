package com.example.demo.controller;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;

import com.example.demo.dto.ReporteRequest;
import com.example.demo.dto.ReporteResponse;
import com.example.demo.dto.RevisionRequest;
import com.example.demo.entity.EstadoReporte;
import com.example.demo.service.ReporteService;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    // Crear un reporte (cualquier usuario con sesión).
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReporteResponse crear(@RequestBody ReporteRequest request, Authentication auth) {
        return reporteService.crear(auth.getName(), request);
    }

    // Listar por estado (solo moderadores). Ej: GET /api/reportes?estado=PENDIENTE
    @GetMapping
    public List<ReporteResponse> listar(
            @RequestParam(defaultValue = "PENDIENTE") EstadoReporte estado, Authentication auth) {
        return reporteService.listar(auth.getName(), estado);
    }

    // Eliminar el contenido reportado.
    @PutMapping("/{id}/eliminar-contenido")
    public ReporteResponse eliminarContenido(@PathVariable Long id,
            @RequestBody(required = false) RevisionRequest cuerpo, Authentication auth) {
        return reporteService.eliminarContenido(auth.getName(), id, cuerpo == null ? null : cuerpo.nota());
    }

    // Descartar el reporte sin tocar el contenido.
    @PutMapping("/{id}/descartar")
    public ReporteResponse descartar(@PathVariable Long id,
            @RequestBody(required = false) RevisionRequest cuerpo, Authentication auth) {
        return reporteService.descartar(auth.getName(), id, cuerpo == null ? null : cuerpo.nota());
    }

    // Errores → códigos HTTP correctos (mismo criterio que ObraController).
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String datosIncorrectos(IllegalArgumentException e) { return e.getMessage(); }

    @ExceptionHandler(SecurityException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String sinPermisos(SecurityException e) { return e.getMessage(); }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String noEncontrado(NoSuchElementException e) { return e.getMessage(); }
}