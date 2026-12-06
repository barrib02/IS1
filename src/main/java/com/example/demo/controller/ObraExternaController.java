package com.example.demo.controller;

import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.SearchResultDTO;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;

import com.example.demo.entity.GeneroObra;
import com.example.demo.service.GeneroExternoMapper;
import com.example.demo.service.ObraExternaService;
import com.example.demo.service.SimilaresExternasService;

@RestController
@RequestMapping("/api/obras/externas")
public class ObraExternaController {

	private final ObraExternaService obraExternaService;
	private final SimilaresExternasService similaresExternasService;
	private final GeneroExternoMapper generoExternoMapper = new GeneroExternoMapper();

	public ObraExternaController(ObraExternaService obraExternaService,
			SimilaresExternasService similaresExternasService) {
		this.obraExternaService = obraExternaService;
		this.similaresExternasService = similaresExternasService;
	}

	// Datos necesarios para identificar una obra externa.
	public record ReferenciaExternaRequest(String fuenteApi, String idExterno, TipoObra tipo, String titulo,
			String idioma, List<String> generos) {

		public ReferenciaExternaRequest(String fuenteApi, String idExterno, TipoObra tipo, String titulo,
				String idioma) {

			this(fuenteApi, idExterno, tipo, titulo, idioma, null);
		}
	}

	// Devolvemos únicamente el identificador de Neon.
	public record ReferenciaExternaResponse(Long id) {
	}

	// Obtiene o crea la referencia cuando el usuario guarda una interacción.
	@PostMapping
	public ReferenciaExternaResponse obtenerOCrearReferencia(@RequestBody ReferenciaExternaRequest request,
			Authentication authentication) {
		if (authentication == null || !authentication.isAuthenticated()
				|| "anonymousUser".equals(authentication.getPrincipal())) {
			throw new SecurityException("Debes iniciar sesión para guardar esta obra");
		}
		Set<GeneroObra> generos = generoExternoMapper.convertirGeneros(request.generos());

		Set<String> generosExternos = generoExternoMapper.convertirGenerosDesconocidos(request.generos());

		Obra obra;

		if (!generosExternos.isEmpty()) {

			obra = obraExternaService.obtenerOCrearReferencia(request.fuenteApi(), request.idExterno(), request.tipo(),
					request.titulo(), request.idioma(), generos, generosExternos);

		} else if (!generos.isEmpty()) {

			obra = obraExternaService.obtenerOCrearReferencia(request.fuenteApi(), request.idExterno(), request.tipo(),
					request.titulo(), request.idioma(), generos);

		} else {

			obra = obraExternaService.obtenerOCrearReferencia(request.fuenteApi(), request.idExterno(), request.tipo(),
					request.titulo(), request.idioma());
		}

		return new ReferenciaExternaResponse(obra.getId());
	}

	// Consulta si una obra externa ya existe en Neon. No crea ni modifica
	// registros.
	@GetMapping
	public ReferenciaExternaResponse buscarReferencia(@RequestParam String fuenteApi, @RequestParam String idExterno,
			@RequestParam TipoObra tipo) {
		Obra obra = obraExternaService.buscarReferencia(fuenteApi, idExterno, tipo)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"La obra todavía no tiene una referencia en Neon"));
		return new ReferenciaExternaResponse(obra.getId());
	}

	// Obras similares (por géneros) de una obra externa. Público.
	@GetMapping("/similares")
	public List<SearchResultDTO> similares(@RequestParam String fuenteApi, @RequestParam String idExterno,
			@RequestParam TipoObra tipo) {
		return similaresExternasService.obtener(fuenteApi, idExterno, tipo);
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public String datosIncorrectos(IllegalArgumentException error) {
		return error.getMessage();
	}

	@ExceptionHandler(SecurityException.class)
	@ResponseStatus(HttpStatus.FORBIDDEN)
	public String sinPermisos(SecurityException error) {
		return error.getMessage();
	}
}