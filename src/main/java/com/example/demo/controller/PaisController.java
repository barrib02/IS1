package com.example.demo.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.service.PaisService;

@RestController
@RequestMapping("/api/pais")
public class PaisController {

	private final PaisService paisService;

	public PaisController(PaisService paisService) {
		this.paisService = paisService;
	}

	public record PaisRequest(String pais) {
	}

	@GetMapping
	public Map<String, String> obtenerPais(Authentication auth) {

		comprobarSesion(auth);

		return Map.of("pais", paisService.obtenerPais(auth.getName()));
	}

	@GetMapping("/disponibles")
	public List<Map<String, String>> obtenerPaises(Authentication auth) {

		comprobarSesion(auth);

		return paisService.obtenerPaises();
	}

	@PutMapping
	public Map<String, String> actualizarPais(Authentication auth, @RequestBody PaisRequest peticion) {

		comprobarSesion(auth);

		try {

			String pais = paisService.actualizarPais(auth.getName(), peticion.pais());

			return Map.of("pais", pais);

		} catch (IllegalArgumentException error) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, error.getMessage());
		}
	}

	private void comprobarSesion(Authentication auth) {

		if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {

			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
		}
	}
}