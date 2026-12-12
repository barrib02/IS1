package com.example.demo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.NivelResponse;
import com.example.demo.service.NivelService;

@RestController
@RequestMapping("/api/nivel")
public class NivelController {

	private final NivelService nivelService;

	public NivelController(NivelService nivelService) {
		this.nivelService = nivelService;
	}

	// Mi nivel y mi progreso hacia el siguiente.
	@GetMapping
	public NivelResponse miNivel(Authentication auth) {
		return nivelService.miNivel(auth.getName());
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public String manejarError(IllegalArgumentException error) {
		return error.getMessage();
	}
}