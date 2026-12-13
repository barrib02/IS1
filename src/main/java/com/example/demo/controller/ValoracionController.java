
package com.example.demo.controller;

import com.example.demo.entity.Valoracion;
import com.example.demo.service.ValoracionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.http.ResponseEntity;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.service.PerfilService;

@RestController
@RequestMapping("/api/valoraciones")
public class ValoracionController {

	private final ValoracionService valoracionService;

	private final PerfilService perfilService;

	public ValoracionController(ValoracionService valoracionService, PerfilService perfilService) {
		this.valoracionService = valoracionService;
		this.perfilService = perfilService;
	}

	// Id del usuario autenticado
	private Long usuarioActual(Authentication auth) {
		if (auth == null) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
		}
		return perfilService.obtenerUsuarioPorEmail(auth.getName()).getId();
	}

	// Solo el autor puede modificar o eliminar su valoración
	private void exigirAutor(Long id, Authentication auth) {
		Long actual = usuarioActual(auth);
		Valoracion v = valoracionService.obtenerValoracion(id);
		if (v.getUsuarioId() == null || !v.getUsuarioId().equals(actual)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes modificar tus propias valoraciones");
		}
	}

	// Buscar la valoración más reciente de una obra
	@GetMapping("/obra/{obraId}")
	public Valoracion obtenerValoracionPorObra(@PathVariable Long obraId) {
		return valoracionService.obtenerValoracionPorObra(obraId);
	}

	// Crear valoración
	@PostMapping
	public Valoracion crearValoracion(@RequestBody Valoracion valoracion, Authentication auth) {
		valoracion.setUsuarioId(usuarioActual(auth));
		return valoracionService.crearValoracion(valoracion);
	}

	// Consultar una valoración por su ID
	@GetMapping("/{id}")
	public Valoracion obtenerValoracion(@PathVariable Long id) {
		return valoracionService.obtenerValoracion(id);
	}

	// Editar valoración
	@PutMapping("/{id}")
	public Valoracion editarValoracion(@PathVariable Long id, @RequestBody Valoracion valoracion,
			Authentication auth) {
		exigirAutor(id, auth);

		return valoracionService.editarValoracion(id, valoracion.getPuntuacion());
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public String manejarError(IllegalArgumentException error) {
		return error.getMessage();
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> eliminarValoracion(@PathVariable Long id, Authentication auth) {
		exigirAutor(id, auth);
		valoracionService.eliminarValoracion(id);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/obra/{obraId}/usuario/{usuarioId}")
	public ResponseEntity<Valoracion> obtenerValoracionPorUsuarioYObra(@PathVariable Long obraId,
			@PathVariable Long usuarioId) {

		Valoracion valoracion = valoracionService.obtenerValoracionPorUsuarioYObra(usuarioId, obraId);
		if (valoracion == null) {
			return ResponseEntity.notFound().build();
		}
		return ResponseEntity.ok(valoracion);
	}

	// Obtener ranking de obras mejor valoradas
	@GetMapping("/ranking")
	public List<Object[]> obtenerRanking() {
		return valoracionService.obtenerRanking();
	}
}
