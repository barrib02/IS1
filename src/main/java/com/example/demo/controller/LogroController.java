package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.LogroResponse;
import com.example.demo.service.LogroService;

@RestController
@RequestMapping("/api/logros")
public class LogroController {

	private final LogroService logroService;

	public LogroController(LogroService logroService) {
		this.logroService = logroService;
	}

	// Mis logros (conseguidos y bloqueados).
	@GetMapping
	public List<LogroResponse> misLogros(Authentication auth) {
		return logroService.misLogros(auth.getName());
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public String manejarError(IllegalArgumentException error) {
		return error.getMessage();
	}
}