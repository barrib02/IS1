package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.SearchResultDTO;
import com.example.demo.entity.Usuario;
import com.example.demo.service.PerfilService;
import com.example.demo.service.RecomendacionService;

@RestController
@RequestMapping("/api/recomendaciones")
public class RecomendacionController {

	private final RecomendacionService recomendacionService;
	private final PerfilService perfilService;

	public RecomendacionController(RecomendacionService recomendacionService, PerfilService perfilService) {

		this.recomendacionService = recomendacionService;
		this.perfilService = perfilService;
	}

	@GetMapping
	public List<SearchResultDTO> recomendar(Authentication authentication) {

		if (authentication == null || !authentication.isAuthenticated()
				|| "anonymousUser".equals(authentication.getPrincipal())) {

			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
		}

		Usuario usuario = perfilService.obtenerUsuarioPorEmail(authentication.getName());

		return recomendacionService.recomendar(usuario.getId());
	}
}