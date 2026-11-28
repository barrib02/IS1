package com.example.demo.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.example.demo.service.LikeValoracionService;

@RestController
@RequestMapping("/api/valoraciones")
public class LikeValoracionController {

	private final LikeValoracionService service;

	public LikeValoracionController(LikeValoracionService service) {

		this.service = service;
	}

	@PostMapping("/{id}/like")
	public long toggleLike(@PathVariable Long id, Authentication auth) {

		return service.toggleLike(auth.getName(), id);
	}

	@GetMapping("/{id}/likes")
	public long contarLikes(@PathVariable Long id) {

		return service.contarLikes(id);
	}
}