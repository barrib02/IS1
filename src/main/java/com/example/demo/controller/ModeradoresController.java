package com.example.demo.controller;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.ModeradorDTO;
import com.example.demo.service.GestionModeradoresService;

// H8.1 - Gestión de moderadores (solo moderadores; lo comprueba el servicio).
@RestController
@RequestMapping("/api/moderacion/moderadores")
public class ModeradoresController {

	private final GestionModeradoresService service;

	public ModeradoresController(GestionModeradoresService service) {
		this.service = service;
	}

	@GetMapping
	public List<ModeradorDTO> listar(Authentication auth) {
		return service.listar(auth.getName());
	}

	@GetMapping("/buscar")
	public List<ModeradorDTO> buscar(@RequestParam String texto, Authentication auth) {
		return service.buscar(auth.getName(), texto);
	}

	@PutMapping("/{id}/dar")
	public ModeradorDTO dar(@PathVariable Long id, Authentication auth) {
		return service.darRol(auth.getName(), id);
	}

	@PutMapping("/{id}/quitar")
	public ModeradorDTO quitar(@PathVariable Long id, Authentication auth) {
		return service.quitarRol(auth.getName(), id);
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public String datosIncorrectos(IllegalArgumentException e) {
		return e.getMessage();
	}

	@ExceptionHandler(SecurityException.class)
	@ResponseStatus(HttpStatus.FORBIDDEN)
	public String sinPermisos(SecurityException e) {
		return e.getMessage();
	}

	@ExceptionHandler(NoSuchElementException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public String noEncontrado(NoSuchElementException e) {
		return e.getMessage();
	}
}