package com.example.demo.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.SearchResultDTO;
import com.example.demo.dto.TmdbObraDTO;
import com.example.demo.entity.TipoObra;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

// Recomendaciones de obras externas: se calculan al momento con los géneros
// que devuelve su propia API. No se guarda nada en Neon.
@Service
public class SimilaresExternasService {

    private static final int MINIMO = 5;
    private static final int MAXIMO = 8;

    private final TmdbService tmdbService;
    private final GoogleBooksService googleBooksService;
    private final RawgService rawgService;
    private final TmdbObraMapper tmdbObraMapper;
    private final TmdbResultadoMapper tmdbResultadoMapper;
    private final TmdbGeneroMapper tmdbGeneroMapper;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    public SimilaresExternasService(TmdbService tmdbService, GoogleBooksService googleBooksService,
            RawgService rawgService, TmdbObraMapper tmdbObraMapper,
            TmdbResultadoMapper tmdbResultadoMapper, TmdbGeneroMapper tmdbGeneroMapper) {
        this.tmdbService = tmdbService;
        this.googleBooksService = googleBooksService;
        this.rawgService = rawgService;
        this.tmdbObraMapper = tmdbObraMapper;
        this.tmdbResultadoMapper = tmdbResultadoMapper;
        this.tmdbGeneroMapper = tmdbGeneroMapper;
    }

    public List<SearchResultDTO> obtener(String fuenteApi, String idExterno, TipoObra tipo) {
        if (fuenteApi == null || idExterno == null || idExterno.isBlank() || tipo == null) {
            throw new IllegalArgumentException("Faltan datos para buscar obras similares");
        }
        try {
            if ("TMDB".equals(fuenteApi) && (tipo == TipoObra.PELICULA || tipo == TipoObra.SERIE)) {
                return tmdb(idExterno, tipo);
            }
            if ("GOOGLE_BOOKS".equals(fuenteApi) && tipo == TipoObra.LIBRO) {
                return libros(idExterno);
            }
            if ("RAWG".equals(fuenteApi) && tipo == TipoObra.VIDEOJUEGO) {
                return videojuegos(idExterno);
            }
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se han podido cargar las recomendaciones");
        }
        throw new IllegalArgumentException("La API de origen no corresponde al tipo de obra");
    }

    // ---------- Películas y series ----------
    private List<SearchResultDTO> tmdb(String id, TipoObra tipo) {
        String ficha = tipo == TipoObra.PELICULA ? tmdbService.obtenerPelicula(id) : tmdbService.obtenerSerie(id);
        List<Integer> ids = new ArrayList<>();
        for (JsonNode g : jsonMapper.readTree(ficha).path("genres")) {
            ids.add(g.path("id").asInt());
        }
        Set<String> base = tmdbGeneroMapper.convertirGeneros(ids).stream().map(Enum::name)
                .collect(Collectors.toSet());

        String descubrir;
        if (ids.isEmpty()) {
            descubrir = tipo == TipoObra.PELICULA ? tmdbService.obtenerPeliculasPopulares()
                    : tmdbService.obtenerSeriesPopulares();
        } else {
            String filtro = ids.stream().map(String::valueOf).collect(Collectors.joining("|"));
            descubrir = tipo == TipoObra.PELICULA ? tmdbService.obtenerPeliculasPorGenero(filtro)
                    : tmdbService.obtenerSeriesPorGenero(filtro);
        }

        List<SearchResultDTO> lista = new ArrayList<>();
        for (TmdbObraDTO o : tmdbObraMapper.convertirResultados(descubrir, tipo.name())) {
            if (String.valueOf(o.getTmdbId()).equals(id)) {
                continue;
            }
            SearchResultDTO dto = tmdbResultadoMapper.convertir(o);
            dto.setGenerosCompartidos(
                    o.getGeneros().stream().map(Enum::name).filter(base::contains).sorted().toList());
            lista.add(dto);
        }
        return ordenar(lista);
    }

    // ---------- Libros ----------
    private List<SearchResultDTO> libros(String id) {
        JsonNode ficha = jsonMapper.readTree(googleBooksService.obtenerLibro(id));
        List<String> temas = new ArrayList<>();
        for (JsonNode c : ficha.path("volumeInfo").path("categories")) {
            String[] partes = c.asText("").split("/");
            String tema = (partes.length > 1 ? partes[1] : partes[0]).trim();
            if (!tema.isBlank() && !temas.contains(tema)) {
                temas.add(tema);
            }
        }
        if (temas.isEmpty()) {
            temas.add("fiction");
        }

        Map<String, SearchResultDTO> porId = new LinkedHashMap<>();
        for (String tema : temas.stream().limit(3).toList()) {
            try {
                anadirLibros(porId, id, googleBooksService.buscarLibrosPorTematica("\"" + tema + "\""), tema);
            } catch (RuntimeException ignorado) {
                // Si un tema falla, seguimos con los demás.
            }
        }
        if (porId.size() < MINIMO) {
            anadirLibros(porId, id, googleBooksService.obtenerLibrosRecomendados(), null);
        }
        return ordenar(new ArrayList<>(porId.values()));
    }

    private void anadirLibros(Map<String, SearchResultDTO> porId, String idBase, String json, String tema) {
        for (JsonNode libro : jsonMapper.readTree(json).path("items")) {
            String libroId = libro.path("id").asText("");
            JsonNode info = libro.path("volumeInfo");
            String titulo = info.path("title").asText("");
            if (libroId.isBlank() || titulo.isBlank() || libroId.equals(idBase)) {
                continue;
            }
            SearchResultDTO dto = porId.computeIfAbsent(libroId, k -> {
                SearchResultDTO nuevo = new SearchResultDTO(null, titulo, TipoObra.LIBRO.name());
                nuevo.setFuenteApi("GOOGLE_BOOKS");
                nuevo.setIdExterno(libroId);
                String portada = info.path("imageLinks").path("thumbnail").asText("");
                if (!portada.isBlank()) {
                    nuevo.setImagenUrl(portada.replaceFirst("^http:", "https:"));
                }
                nuevo.setGenerosCompartidos(new ArrayList<>());
                return nuevo;
            });
            if (tema != null && !dto.getGenerosCompartidos().contains(tema)) {
                dto.getGenerosCompartidos().add(tema);
            }
        }
    }

    // ---------- Videojuegos ----------
    private List<SearchResultDTO> videojuegos(String id) {
        JsonNode ficha = jsonMapper.readTree(rawgService.obtenerVideojuego(id));
        Map<String, String> generos = new LinkedHashMap<>(); // slug -> nombre
        for (JsonNode g : ficha.path("genres")) {
            generos.put(g.path("slug").asText(""), g.path("name").asText(""));
        }
        Set<String> nombresBase = Set.copyOf(generos.values());

        Map<String, SearchResultDTO> porId = new LinkedHashMap<>();
        if (generos.isEmpty()) {
            anadirJuegos(porId, id, rawgService.obtenerVideojuegosPopulares(), nombresBase);
        }
        for (String slug : generos.keySet().stream().limit(3).toList()) {
            try {
                anadirJuegos(porId, id, rawgService.obtenerVideojuegosPorGenero(slug), nombresBase);
            } catch (RuntimeException ignorado) {
                // Si un género falla, seguimos con los demás.
            }
        }
        return ordenar(new ArrayList<>(porId.values()));
    }

    private void anadirJuegos(Map<String, SearchResultDTO> porId, String idBase, String json,
            Set<String> nombresBase) {
        for (JsonNode juego : jsonMapper.readTree(json).path("results")) {
            String juegoId = juego.path("id").asText("");
            String titulo = juego.path("name").asText("");
            if (juegoId.isBlank() || titulo.isBlank() || juegoId.equals(idBase) || porId.containsKey(juegoId)) {
                continue;
            }
            SearchResultDTO dto = new SearchResultDTO(null, titulo, TipoObra.VIDEOJUEGO.name());
            dto.setFuenteApi("RAWG");
            dto.setIdExterno(juegoId);
            String portada = juego.path("background_image").asText("");
            if (!portada.isBlank() && !"null".equals(portada)) {
                dto.setImagenUrl(portada.replaceFirst("^http:", "https:"));
            }
            List<String> compartidos = new ArrayList<>();
            for (JsonNode g : juego.path("genres")) {
                String nombre = g.path("name").asText("");
                if (nombresBase.contains(nombre)) {
                    compartidos.add(nombre);
                }
            }
            dto.setGenerosCompartidos(compartidos);
            porId.put(juegoId, dto);
        }
    }

    // Las que más géneros comparten, primero.
    private List<SearchResultDTO> ordenar(List<SearchResultDTO> lista) {
        return lista.stream()
                .sorted(Comparator.comparingInt((SearchResultDTO d) -> d.getGenerosCompartidos() == null ? 0
                        : d.getGenerosCompartidos().size()).reversed())
                .limit(MAXIMO).toList();
    }
}