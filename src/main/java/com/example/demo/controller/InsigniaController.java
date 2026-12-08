package com.example.demo.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.InsigniaResponse;
import com.example.demo.service.InsigniaService;

@RestController
@RequestMapping("/api/insignias")
public class InsigniaController {

	private final InsigniaService insigniaService;

	public InsigniaController(InsigniaService insigniaService) {
		this.insigniaService = insigniaService;
	}

	// Mis insignias (conseguidas y bloqueadas).
	@GetMapping
	public List<InsigniaResponse> misInsignias(Authentication auth) {
		return insigniaService.misInsignias(auth.getName());
	}
}