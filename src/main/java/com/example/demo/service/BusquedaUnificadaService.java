package com.example.demo.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.Comparator;
import java.util.Locale;
import java.text.Normalizer;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import jakarta.annotation.PreDestroy;

import org.springframework.stereotype.Service;

import com.example.demo.dto.SearchResultDTO;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
public class BusquedaUnificadaService {

	private final ObraService obraService;
	private final TmdbService tmdbService;
	private final GoogleBooksService googleBooksService;
	private final RawgService rawgService;
	private final TmdbObraMapper tmdbObraMapper;
	private final TmdbResultadoMapper tmdbResultadoMapper;
	private final PopularidadService popularidadService;

	private final JsonMapper jsonMapper = new JsonMapper();
	private final CacheBusquedaExterna cache = new CacheBusquedaExterna();

	private final EjecutorBusquedaExterna ejecutor;

	public BusquedaUnificadaService(ObraService obraService, TmdbService tmdbService, TmdbObraMapper tmdbObraMapper,
			TmdbResultadoMapper tmdbResultadoMapper, GoogleBooksService googleBooksService, RawgService rawgService,
			PopularidadService popularidadService, EjecutorBusquedaExterna ejecutor) {

		this.obraService = obraService;
		this.tmdbService = tmdbService;
		this.tmdbObraMapper = tmdbObraMapper;
		this.tmdbResultadoMapper = tmdbResultadoMapper;
		this.googleBooksService = googleBooksService;
		this.rawgService = rawgService;
		this.popularidadService = popularidadService;
		this.ejecutor = ejecutor;
	}

	// Mantiene la compatibilidad con las búsquedas anteriores.
	public List<SearchResultDTO> buscar(String titulo, TipoObra tipo) {
		return buscar(titulo, tipo, null);
	}

	// Combina, filtra y ordena los resultados de la búsqueda.
	public List<SearchResultDTO> buscar(String titulo, TipoObra tipo, String idioma) {

		String idiomaNormalizado = normalizarIdioma(idioma);

		List<SearchResultDTO> resultados = buscarInternamente(titulo, tipo, false, idiomaNormalizado);

		if (idiomaNormalizado != null) {
			resultados = resultados.stream().filter(dto -> "PELICULA".equals(dto.getTipo())
					|| "SERIE".equals(dto.getTipo()) || idiomaNormalizado.equals(normalizarIdioma(dto.getIdioma())))
					.toList();
		}

		completarPopularidadInterna(resultados);

		return ordenarResultados(resultados, titulo, idiomaNormalizado);
	}

	// Recupera la popularidad interna de las obras registradas.
	private void completarPopularidadInterna(List<SearchResultDTO> resultados) {

		List<Long> ids = resultados.stream().map(SearchResultDTO::getId).filter(id -> id != null).distinct().toList();

		if (ids.isEmpty()) {
			return;
		}

		Map<Long, Long> popularidades = popularidadService.calcularPopularidad(ids);

		for (SearchResultDTO dto : resultados) {

			if (dto.getId() != null) {
				dto.setPopularidadInterna(popularidades.getOrDefault(dto.getId(), 0L));
			}
		}
	}

	// Ordena los resultados según su relevancia global.
	private List<SearchResultDTO> ordenarResultados(List<SearchResultDTO> resultados, String titulo, String idioma) {

		List<SearchResultDTO> ordenados = new ArrayList<>(resultados);

		ordenados.sort(Comparator.comparingDouble((SearchResultDTO dto) -> calcularRelevancia(dto, titulo, idioma))
				.reversed());

		return ordenados;
	}

	// Combina similitud, popularidad externa, interna e idioma.
	private double calcularRelevancia(SearchResultDTO dto, String titulo, String idioma) {

		double similitud = calcularSimilitud(titulo, dto.getTitulo()) / 400.0;

		double popularidadExterna = normalizarPopularidad(dto);

		double popularidadInterna = normalizarPopularidadInterna(dto);

		double preferenciaIdioma = idioma == null && "es".equals(normalizarIdioma(dto.getIdioma())) ? 1.0 : 0.0;

		return similitud * 45 + popularidadExterna * 25 + popularidadInterna * 20 + preferenciaIdioma * 10;
	}

	// Normaliza la popularidad proporcionada por las APIs externas.
	private double normalizarPopularidad(SearchResultDTO dto) {

		Double popularidad = dto.getPopularidad();

		if (popularidad == null || !Double.isFinite(popularidad) || popularidad <= 0) {
			return 0.0;
		}

		String fuente = dto.getFuenteApi();

		double referencia = 100.0;

		if ("TMDB".equals(fuente)) {
			referencia = 50.0;
		} else if ("GOOGLE_BOOKS".equals(fuente)) {
			referencia = 100.0;
		} else if ("RAWG".equals(fuente)) {
			referencia = 1000.0;
		}

		return popularidad / (popularidad + referencia);
	}

	// Normaliza la popularidad obtenida dentro de Shelfie.
	private double normalizarPopularidadInterna(SearchResultDTO dto) {

		Long popularidad = dto.getPopularidadInterna();

		if (popularidad == null || popularidad <= 0) {
			return 0.0;
		}

		return popularidad / (popularidad + 50.0);
	}

	// Calcula la relevancia de un titulo respecto a la busqueda.
	private int calcularSimilitud(String busqueda, String titulo) {

		String texto = normalizarTitulo(busqueda);
		String nombre = normalizarTitulo(titulo);

		if (texto.isEmpty() || nombre.isEmpty()) {
			return 0;
		}

		// Coincidencia exacta.
		if (nombre.equals(texto)) {
			return 400;
		}

		// El titulo comienza por el texto buscado.
		if (nombre.startsWith(texto)) {
			return 300;
		}

		// El titulo contiene el texto buscado.
		if (nombre.contains(texto)) {
			return 200;
		}

		// Coincidencias parciales de palabras.
		int coincidencias = 0;

		for (String palabra : texto.split(" ")) {

			if (nombre.contains(palabra)) {
				coincidencias++;
			}
		}

		return 100 * coincidencias / texto.split(" ").length;
	}

	// Elimina diferencias de mayusculas, tildes y puntuacion.
	private String normalizarTitulo(String titulo) {

		if (titulo == null) {
			return "";
		}

		return Normalizer.normalize(titulo, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
				.replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
	}

	// Normaliza los códigos de idioma.
	private String normalizarIdioma(String idioma) {

		if (idioma == null || idioma.isBlank()) {
			return null;
		}

		return idioma.trim().toLowerCase(Locale.ROOT);
	}

	// Búsqueda previa al registro manual.
	public List<SearchResultDTO> comprobarAntesDeRegistrar(String titulo, TipoObra tipo) {

		if (titulo == null || titulo.isBlank()) {
			throw new IllegalArgumentException("El título es obligatorio");
		}

		if (tipo == null) {
			throw new IllegalArgumentException("El tipo de obra es obligatorio");
		}

		return buscarInternamente(titulo.trim(), tipo, true, null);
	}

	private List<SearchResultDTO> buscarInternamente(String titulo, TipoObra tipo, boolean comprobacionEstricta,
			String idioma) {

		Map<String, SearchResultDTO> resultados = new LinkedHashMap<>();

		// Recuperamos primero las obras existentes en Neon.
		for (Obra obra : obraService.buscar(titulo, tipo)) {

			// Las obras originales deben estar validadas.
			if (obra.getFuenteApi() == null && !obra.isValidada()) {
				continue;
			}

			SearchResultDTO dto = new SearchResultDTO(obra.getId(), obra.getTitulo(),
					obra.getTipo() == null ? "" : obra.getTipo().name());

			dto.setFuenteApi(obra.getFuenteApi());
			dto.setIdExterno(obra.getIdExterno());
			dto.setImagenUrl(obra.getImagenUrl());
			dto.setIdioma(obra.getIdioma());

			incorporarResultado(resultados, dto);
		}

		// Sin texto no consultamos las APIs externas.
		if (titulo == null || titulo.isBlank()) {
			return new ArrayList<>(resultados.values());
		}

		List<ConsultaExterna> consultas = new ArrayList<>();

		if (tipo == null || tipo == TipoObra.LIBRO) {

			consultas.add(new ConsultaExterna("Google Books", "GOOGLE_BOOKS",
					() -> idioma == null ? googleBooksService.buscarLibros(titulo)
							: googleBooksService.buscarLibros(titulo, idioma),
					this::convertirLibros));
		}

		if (tipo == null || tipo == TipoObra.PELICULA) {

			consultas.add(new ConsultaExterna("TMDB películas", "TMDB_PELICULA",
					() -> "en".equals(idioma) ? tmdbService.buscarPeliculas(titulo, idioma)
							: tmdbService.buscarPeliculas(titulo),
					json -> convertirTmdb(json, "PELICULA")));
		}

		if (tipo == null || tipo == TipoObra.SERIE) {

			consultas.add(new ConsultaExterna("TMDB series", "TMDB_SERIE",
					() -> "en".equals(idioma) ? tmdbService.buscarSeries(titulo, idioma)
							: tmdbService.buscarSeries(titulo),
					json -> convertirTmdb(json, "SERIE")));
		}

		if (tipo == null || tipo == TipoObra.VIDEOJUEGO) {

			consultas.add(new ConsultaExterna("RAWG", "RAWG", () -> rawgService.buscarVideojuegos(titulo),
					this::convertirVideojuegos));
		}

		// Las comprobaciones de duplicados consultan
		// directamente las APIs, sin utilizar la caché.
		if (comprobacionEstricta) {

			for (ConsultaExterna consulta : consultas) {

				consultarApi(resultados, consulta.nombre(), () -> consulta.conversor().apply(consulta.peticion().get()),
						true);
			}

		} else {

			List<CompletableFuture<List<SearchResultDTO>>> futuros = new ArrayList<>();

			// Lanzamos todas las consultas antes de esperar.
			for (ConsultaExterna consulta : consultas) {

				futuros.add(ejecutor.ejecutar(() -> consultarConCache(consulta, titulo, idioma)));
			}

			// Incorporamos los resultados en el orden original.
			for (int i = 0; i < consultas.size(); i++) {

				CompletableFuture<List<SearchResultDTO>> futuro = futuros.get(i);

				consultarApi(resultados, consultas.get(i).nombre(), futuro::join, false);
			}
		}

		return new ArrayList<>(resultados.values());
	}

	// Gestiona las consultas a las APIs externas.
	private void consultarApi(Map<String, SearchResultDTO> resultados, String nombreApi,
			Supplier<List<SearchResultDTO>> consulta, boolean comprobacionEstricta) {

		try {

			for (SearchResultDTO dto : consulta.get()) {
				incorporarResultado(resultados, dto);
			}

		} catch (RuntimeException e) {

			System.err.println("Error al consultar " + nombreApi + ": " + e.getClass().getSimpleName());

			if (comprobacionEstricta) {

				throw new org.springframework.web.server.ResponseStatusException(
						org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
						"No se ha podido consultar " + nombreApi + ". Inténtalo de nuevo antes de registrar la obra.");
			}
		}
	}

	// Evita duplicados utilizando fuente, tipo e identificador.
	private void incorporarResultado(Map<String, SearchResultDTO> resultados, SearchResultDTO dto) {

		if (dto == null || dto.getTitulo() == null || dto.getTitulo().isBlank()) {
			return;
		}

		String referencia;

		if (dto.getFuenteApi() != null && dto.getIdExterno() != null && !dto.getIdExterno().isBlank()) {

			referencia = dto.getFuenteApi() + ":" + dto.getTipo() + ":" + dto.getIdExterno();

		} else if (dto.getId() != null) {

			referencia = "NEON:" + dto.getId();

		} else {
			return;
		}

		SearchResultDTO existente = resultados.get(referencia);

		// Si la obra todavía no existe, la incorporamos.
		if (existente == null) {
			resultados.put(referencia, dto);
			return;
		}

		// Prioriza el título localizado recibido de TMDB.
		if ("TMDB".equals(dto.getFuenteApi()) && dto.getId() == null && dto.getTitulo() != null
				&& !dto.getTitulo().isBlank()) {

			existente.setTitulo(dto.getTitulo());
		}

		// Completa la imagen si todavía no está disponible.
		if (existente.getImagenUrl() == null || existente.getImagenUrl().isBlank()) {

			existente.setImagenUrl(dto.getImagenUrl());
		}

		// Completa el idioma si todavía no está disponible.
		if (existente.getIdioma() == null || existente.getIdioma().isBlank()) {

			existente.setIdioma(dto.getIdioma());
		}

		// Actualiza la popularidad externa.
		if (dto.getPopularidad() != null) {
			existente.setPopularidad(dto.getPopularidad());
		}
	}

	// Comprueba que la API ha devuelto una respuesta válida.
	private JsonNode validarRespuestaApi(String json) {

		if (json == null || json.isBlank()) {

			throw new IllegalStateException("La API ha devuelto una respuesta vacía");
		}

		JsonNode raiz = jsonMapper.readTree(json);

		if (raiz == null || !raiz.isObject()) {

			throw new IllegalStateException("La respuesta de la API no es válida");
		}

		return raiz;
	}

	private List<SearchResultDTO> convertirTmdb(String json, String tipo) {

		JsonNode raiz = validarRespuestaApi(json);

		if (!raiz.path("results").isArray()) {

			throw new IllegalStateException("Respuesta de TMDB incorrecta");
		}

		return tmdbObraMapper.convertirResultados(json, tipo).stream().map(tmdbResultadoMapper::convertir).toList();
	}

	// Adapta Google Books al formato común.
	private List<SearchResultDTO> convertirLibros(String json) {

		List<SearchResultDTO> resultados = new ArrayList<>();

		JsonNode raiz = validarRespuestaApi(json);

		// Google Books puede omitir items cuando no hay resultados.
		if (!raiz.path("items").isArray()) {

			if (raiz.path("totalItems").isIntegralNumber() && raiz.path("totalItems").asInt() == 0) {

				return resultados;
			}

			throw new IllegalStateException("Respuesta de Google Books incorrecta");
		}

		for (JsonNode libro : raiz.path("items")) {

			JsonNode info = libro.path("volumeInfo");

			String id = libro.path("id").asText("");
			String titulo = info.path("title").asText("");

			if (id.isBlank() || titulo.isBlank()) {
				continue;
			}

			String imagen = info.path("imageLinks").path("thumbnail").asText("");

			SearchResultDTO dto = crearResultadoExterno("GOOGLE_BOOKS", TipoObra.LIBRO, id, titulo, imagen);

			// Recuperamos el idioma del libro.
			String idioma = info.path("language").asText("");

			dto.setIdioma(idioma.isBlank() ? null : idioma);
			// Utilizamos el numero de valoraciones como indicador de popularidad.
			JsonNode valoraciones = info.path("ratingsCount");

			if (valoraciones.isNumber()) {
				dto.setPopularidad(valoraciones.asDouble());
			}

			resultados.add(dto);
		}

		return resultados;
	}

	// Adapta RAWG al mismo formato común.
	private List<SearchResultDTO> convertirVideojuegos(String json) {

		List<SearchResultDTO> resultados = new ArrayList<>();

		JsonNode raiz = validarRespuestaApi(json);

		if (!raiz.path("results").isArray()) {

			throw new IllegalStateException("Respuesta de RAWG incorrecta");
		}

		for (JsonNode juego : raiz.path("results")) {

			String id = juego.path("id").asText("");
			String titulo = juego.path("name").asText("");

			if (id.isBlank() || titulo.isBlank()) {
				continue;
			}

			String imagen = juego.path("background_image").asText("");

			SearchResultDTO dto = crearResultadoExterno("RAWG", TipoObra.VIDEOJUEGO, id, titulo, imagen);

			// Utilizamos el numero de usuarios que han añadido el juego.
			JsonNode popularidad = juego.path("added");

			if (popularidad.isNumber()) {
				dto.setPopularidad(popularidad.asDouble());
			}

			resultados.add(dto);
		}

		return resultados;
	}

	// Construye los resultados externos de manera uniforme.
	private SearchResultDTO crearResultadoExterno(String fuente, TipoObra tipo, String idExterno, String titulo,
			String imagen) {

		SearchResultDTO dto = new SearchResultDTO(null, titulo, tipo.name());

		dto.setFuenteApi(fuente);
		dto.setIdExterno(idExterno);

		if (imagen != null && !imagen.isBlank()) {
			dto.setImagenUrl(imagen.replaceFirst("^http:", "https:"));
		}

		return dto;
	}

	private record ConsultaExterna(String nombre, String fuente, Supplier<String> peticion,
			Function<String, List<SearchResultDTO>> conversor) {
	}

	private List<SearchResultDTO> consultarConCache(ConsultaExterna consulta, String titulo, String idioma) {

		String clave = consulta.fuente() + "|" + (idioma == null ? "" : idioma) + "|" + titulo;

		String json = cache.obtener(clave).orElse(null);

		if (json != null) {

			return consulta.conversor().apply(json);
		}

		json = consulta.peticion().get();

		// Primero validamos y convertimos la respuesta.
		List<SearchResultDTO> resultados = consulta.conversor().apply(json);

		// Solo guardamos respuestas procesadas correctamente.
		cache.guardar(clave, json);

		return resultados;
	}
}