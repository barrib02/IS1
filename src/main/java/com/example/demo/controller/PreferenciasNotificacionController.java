package com.example.demo.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.PreferenciasNotificacionDTO;
import com.example.demo.service.PreferenciasNotificacionService;

// Solo para usuarios con sesión (SecurityConfig lo protege con anyRequest).
@RestController
@RequestMapping("/api/preferencias-notificaciones")
public class PreferenciasNotificacionController {

	private final PreferenciasNotificacionService service;

	public PreferenciasNotificacionController(PreferenciasNotificacionService service) {
		this.service = service;
	}

	@GetMapping
	public PreferenciasNotificacionDTO obtener(Authentication auth) {
		return service.obtener(auth.getName());
	}

	@PutMapping
	public PreferenciasNotificacionDTO actualizar(@RequestBody PreferenciasNotificacionDTO dto,
			Authentication auth) {
		return service.actualizar(auth.getName(), dto);
	}
}