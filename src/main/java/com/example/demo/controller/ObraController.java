package com.example.demo.controller;

import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.dto.ModeracionRequest;
import com.example.demo.dto.ObraEnvioResponse;
import com.example.demo.dto.ObraRequest;
import com.example.demo.dto.SearchResultDTO;
import com.example.demo.dto.ValidacionResponse;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoValidacion;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;
import com.example.demo.service.ObraService;
import com.example.demo.service.BusquedaUnificadaService;

import java.util.Locale;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ObraController {

	private final ObraService obraService;
	// Servicio que combina los resultados de Neon y TMDB.
	private final BusquedaUnificadaService busquedaUnificadaService;

	// Ahora toda la lógica vive en ObraService; el controlador solo recibe y
	// responde.
	public ObraController(ObraService obraService, BusquedaUnificadaService busquedaUnificadaService) {

		this.obraService = obraService;
		this.busquedaUnificadaService = busquedaUnificadaService;
	}

	// Convierte una obra de Neon en un resultado de búsqueda.
	private SearchResultDTO aDTO(Obra obra) {

		// Conservamos los datos que ya utilizaba el buscador.
		SearchResultDTO resultado = new SearchResultDTO(obra.getId(), obra.getTitulo(),
				obra.getTipo() == null ? "" : obra.getTipo().name());

		// Añadimos la referencia externa si existe.
		resultado.setFuenteApi(obra.getFuenteApi());
		resultado.setIdExterno(obra.getIdExterno());

		// Añadimos la imagen si está almacenada en Neon.
		resultado.setImagenUrl(obra.getImagenUrl());

		return resultado;
	}

	// =====================================================================
	// BÚSQUEDA Y FICHA (sin cambios)
	// =====================================================================

	// Busca obras en Neon y las APIs externas, aplicando los filtros.
	@GetMapping("/search")
	public List<SearchResultDTO> buscar(@RequestParam(required = false) String titulo,
			@RequestParam(required = false) TipoObra tipo, @RequestParam(required = false) String idioma) {

		// Si no se selecciona idioma, se priorizan las obras en español.
		if (idioma == null || idioma.isBlank()) {
			return busquedaUnificadaService.buscar(titulo, tipo);
		}

		return busquedaUnificadaService.buscar(titulo, tipo, idioma);
	}

	@GetMapping("/explorar")
	public List<SearchResultDTO> explorar() {
		return obraService.explorar().stream().map(this::aDTO).collect(Collectors.toList());
	}

	@GetMapping("/work/{id}")
	public ResponseEntity<Obra> obtenerObra(@PathVariable Long id) {
		Obra obra = obraService.obtenerPorId(id);

		if (obra == null) {
			return ResponseEntity.notFound().build();
		}

		return ResponseEntity.ok(obra);
	}

	@GetMapping("/work/{id}/similares")
	public List<SearchResultDTO> obtenerSimilares(@PathVariable Long id) {
		return obraService.obtenerSimilaresConGeneros(id);
	}

	@GetMapping("/sugerencias")
	public List<SearchResultDTO> obtenerSugerencias(@RequestParam String texto,
			@RequestParam(required = false) TipoObra tipo, @RequestParam(required = false) String idioma) {

		if (texto == null || texto.trim().length() < 2) {
			return List.of();
		}

		List<SearchResultDTO> resultados;

		if (idioma == null || idioma.isBlank()) {
			resultados = busquedaUnificadaService.buscar(texto.trim(), tipo);
		} else {
			resultados = busquedaUnificadaService.buscar(texto.trim(), tipo, idioma);
		}

		return resultados.stream().limit(8).collect(Collectors.toList());
	}

	// Mantiene la compatibilidad con las llamadas anteriores.
	public List<SearchResultDTO> obtenerSugerencias(String texto) {
		return obtenerSugerencias(texto, null, null);
	}

	@PutMapping("/work/{id}/estado")
	public ResponseEntity<Obra> cambiarEstado(@PathVariable Long id, @RequestParam EstadoObra estado) {

		Obra obra = obraService.obtenerPorId(id);

		if (obra == null) {
			return ResponseEntity.notFound().build();
		}

		return ResponseEntity.ok(obra);
	}

	// =====================================================================
	// H1.3 - ENVIAR, EDITAR Y CONSULTAR MIS OBRAS
	// =====================================================================
	// Comprueba si una obra ya existe antes de registrarla.
	@GetMapping("/api/obras/comprobar")
	public List<SearchResultDTO> comprobarObra(@RequestParam String titulo, @RequestParam TipoObra tipo) {

		return busquedaUnificadaService.comprobarAntesDeRegistrar(titulo, tipo);
	}

	// Crear una obra (queda pendiente de validación).
	@PostMapping("/api/obras")
	public Obra crearObra(@RequestBody ObraRequest request, Authentication auth) {

		if (request.getTitulo() == null || request.getTitulo().isBlank()) {

			throw new IllegalArgumentException("El título es obligatorio");
		}

		if (request.getTitulo().trim().length() > 255) {

			throw new IllegalArgumentException("El título no puede superar los 255 caracteres");
		}

		if (request.getTipo() == null || request.getTipo().isBlank()) {

			throw new IllegalArgumentException("Elige un tipo de obra");
		}

		TipoObra tipo;

		try {

			tipo = TipoObra.valueOf(request.getTipo().trim().toUpperCase(Locale.ROOT));

		} catch (IllegalArgumentException e) {

			throw new IllegalArgumentException("El tipo de obra no es válido");
		}

		// Comprobamos nuevamente el catálogo antes de guardar.
		List<SearchResultDTO> coincidencias = busquedaUnificadaService
				.comprobarAntesDeRegistrar(request.getTitulo().trim(), tipo);

		// Si existen coincidencias, exigimos confirmación.
		if (!coincidencias.isEmpty() && !request.isCoincidenciasRevisadas()) {

			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Debes revisar las obras existentes antes de continuar");
		}

		// Conservamos el proceso original de creación y moderación.
		return obraService.crear(auth.getName(), request);
	}

	// Editar una obra: solo su autor o un moderador. Si edita el autor, vuelve a
	// PENDIENTE.
	@PutMapping("/api/obras/{id}")
	public Obra editarObra(@PathVariable Long id, @RequestBody ObraRequest request, Authentication auth) {
		return obraService.editar(auth.getName(), id, request);
	}

	// Mis obras enviadas, con su estado y la justificación del moderador.
	@GetMapping("/api/obras/mias")
	public List<ObraEnvioResponse> misObras(Authentication auth) {
		return obraService.misObras(auth.getName());
	}

	// Estado de validación + justificación (ahora devuelve JSON, no solo el texto
	// del estado).
	@GetMapping("/api/obras/{id}/validacion")
	public ValidacionResponse validacion(@PathVariable Long id, Authentication auth) {
		return obraService.consultarValidacion(auth.getName(), id);
	}

	// =====================================================================
	// H8.1 - MODERACIÓN (solo moderadores)
	// =====================================================================

	// Obras por estado. Sustituye al antiguo /api/obras/pendientes.
	// Ejemplo: GET /api/obras/moderacion?estado=PENDIENTE (por defecto)
	@GetMapping("/api/obras/moderacion")
	public List<ObraEnvioResponse> obrasParaModerar(@RequestParam(defaultValue = "PENDIENTE") EstadoValidacion estado,
			Authentication auth) {

		return obraService.listarParaModerar(auth.getName(), estado);
	}

	// Validar con justificación opcional. Body: { "justificacion": "..." }
	@PutMapping("/api/obras/{id}/validar")
	public Obra validarObra(@PathVariable Long id, @RequestBody(required = false) ModeracionRequest cuerpo,
			Authentication auth) {

		return obraService.validar(auth.getName(), id, cuerpo == null ? null : cuerpo.getJustificacion());
	}

	// Rechazar con justificación OBLIGATORIA. Body: { "justificacion": "..." }
	@PutMapping("/api/obras/{id}/rechazar")
	public Obra rechazarObra(@PathVariable Long id, @RequestBody(required = false) ModeracionRequest cuerpo,
			Authentication auth) {

		return obraService.rechazar(auth.getName(), id, cuerpo == null ? null : cuerpo.getJustificacion());
	}

	// =====================================================================
	// ERRORES: texto claro y código HTTP correcto (antes todo daba 500)
	// =====================================================================

	// Datos incorrectos (título vacío, falta justificación...) -> 400
	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public String datosIncorrectos(IllegalArgumentException error) {
		return error.getMessage();
	}

	// Sin permisos (no eres el autor / no eres moderador) -> 403
	@ExceptionHandler(SecurityException.class)
	@ResponseStatus(HttpStatus.FORBIDDEN)
	public String sinPermisos(SecurityException error) {
		return error.getMessage();
	}

	// La obra no existe -> 404
	@ExceptionHandler(NoSuchElementException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public String noEncontrada(NoSuchElementException error) {
		return error.getMessage();
	}

	@GetMapping("/work/{id}/mismo-creador")
	public List<SearchResultDTO> obrasMismoCreador(@PathVariable Long id) {

		return obraService.obtenerObrasMismoCreador(id).stream().map(this::aDTO).collect(Collectors.toList());
	}

	// Subir o cambiar la portada de una obra: POST /api/obras/{id}/imagen
	// El archivo viaja como multipart con el nombre "archivo".
	@PostMapping("/api/obras/{id}/imagen")
	public Obra subirImagenObra(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo,
			Authentication auth) throws IOException {

		return obraService.actualizarImagen(auth.getName(), id, archivo);
	}

	// Si el archivo supera el límite de Spring, devolvemos un texto claro (413).
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	@ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
	public String archivoDemasiadoGrande(MaxUploadSizeExceededException error) {
		return "La imagen no puede superar los 5 MB";
	}

}
