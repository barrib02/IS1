package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.UsuarioResumenDTO;
import com.example.demo.service.SeguimientoService;
import com.example.demo.service.SocialService;

@RestController
@RequestMapping("/api/usuarios")
public class SeguimientoController {

	private final SeguimientoService seguimientoService;
	private final SocialService socialService;

	public SeguimientoController(SeguimientoService seguimientoService, SocialService socialService) {
		this.seguimientoService = seguimientoService;
		this.socialService = socialService;
	}

	// El seguidor de la URL debe ser el usuario de la sesión.
	private void exigirSesionPropia(Long seguidorId, Authentication auth) {
		if (!socialService.idDe(auth.getName()).equals(seguidorId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes actuar en tu nombre");
		}
	}

	// Pasa por SocialService: cuenta pública = directo, solo amigos = solicitud.
	@PostMapping("/{seguidorId}/seguir/{seguidoId}")
	public ResponseEntity<Void> seguir(@PathVariable Long seguidorId, @PathVariable Long seguidoId,
			Authentication auth) {

		exigirSesionPropia(seguidorId, auth);
		socialService.seguir(auth.getName(), seguidoId);
		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{seguidorId}/seguir/{seguidoId}")
	public ResponseEntity<Void> dejarDeSeguir(@PathVariable Long seguidorId, @PathVariable Long seguidoId,
			Authentication auth) {

		exigirSesionPropia(seguidorId, auth);
		socialService.dejarDeSeguir(auth.getName(), seguidoId);
		return ResponseEntity.ok().build();
	}

	// Las listas solo las ve quien tiene acceso al perfil.
	@GetMapping("/{id}/seguidores")
	public List<UsuarioResumenDTO> seguidores(@PathVariable Long id, Authentication auth) {
		socialService.comprobarAcceso(auth.getName(), id);
		return seguimientoService.obtenerSeguidores(id);
	}

	@GetMapping("/{id}/seguidos")
	public List<UsuarioResumenDTO> seguidos(@PathVariable Long id, Authentication auth) {
		socialService.comprobarAcceso(auth.getName(), id);
		return seguimientoService.obtenerSeguidos(id);
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public String manejarError(IllegalArgumentException error) {
		return error.getMessage();
	}
}