package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.example.demo.dto.ComentarioRequest;
import com.example.demo.dto.ComentarioResponse;
import com.example.demo.service.ComentarioService;

// H7.3 - Comentarios en las reseñas.
@RestController
@RequestMapping("/api")
public class ComentarioController {

	private final ComentarioService comentarioService;

	public ComentarioController(ComentarioService comentarioService) {
		this.comentarioService = comentarioService;
	}

	// Email del usuario con sesión, o null si la petición es anónima.
	private String email(Authentication auth) {
		return (auth == null || auth instanceof AnonymousAuthenticationToken) ? null : auth.getName();
	}

	// Ver los comentarios de una reseña (público).
	@GetMapping("/resenas/{resenaId}/comentarios")
	public List<ComentarioResponse> listar(@PathVariable Long resenaId, Authentication auth) {
		return comentarioService.listar(resenaId, email(auth));
	}

	// Comentar una reseña.
	@PostMapping("/resenas/{resenaId}/comentarios")
	@ResponseStatus(HttpStatus.CREATED)
	public ComentarioResponse crear(@PathVariable Long resenaId, @RequestBody ComentarioRequest request,
			Authentication auth) {
		return comentarioService.crear(auth.getName(), resenaId, request.getTexto());
	}

	// Editar mi comentario.
	@PutMapping("/comentarios/{id}")
	public ComentarioResponse editar(@PathVariable Long id, @RequestBody ComentarioRequest request,
			Authentication auth) {
		return comentarioService.editar(auth.getName(), id, request.getTexto());
	}

	// Eliminar mi comentario.
	@DeleteMapping("/comentarios/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void eliminar(@PathVariable Long id, Authentication auth) {
		comentarioService.eliminar(auth.getName(), id);
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public String manejarError(IllegalArgumentException error) {
		return error.getMessage();
	}
}
