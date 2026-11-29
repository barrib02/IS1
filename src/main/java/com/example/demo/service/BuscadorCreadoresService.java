package com.example.demo.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.example.demo.dto.CreadorRefDTO;
import com.example.demo.repository.CreadorRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

// Buscador de creadores: catálogo de Shelfie + TMDB + Google Books + RAWG.
@Service
public class BuscadorCreadoresService {

    private static final int MAX_POR_FUENTE = 6;

    private final CreadorRepository creadorRepository;
    private final TmdbService tmdbService;
    private final GoogleBooksService googleBooksService;
    private final RawgService rawgService;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    public BuscadorCreadoresService(CreadorRepository creadorRepository, TmdbService tmdbService,
            GoogleBooksService googleBooksService, RawgService rawgService) {
        this.creadorRepository = creadorRepository;
        this.tmdbService = tmdbService;
        this.googleBooksService = googleBooksService;
        this.rawgService = rawgService;
    }

    public List<CreadorRefDTO> buscar(String texto) {
        String limpio = texto == null ? "" : texto.trim();
        if (limpio.length() < 2) {
            return List.of();
        }
        List<CreadorRefDTO> resultado = new ArrayList<>();

        // Creadores del catálogo de Shelfie.
        try {
            creadorRepository.findTop6ByNombreContainingIgnoreCase(limpio).forEach(c -> resultado
                    .add(new CreadorRefDTO("SHELFIE", String.valueOf(c.getId()), c.getNombre(), "Creador")));
        } catch (RuntimeException e) {
            System.err.println("Error al buscar creadores en Neon");
        }

        // TMDB: directores, guionistas y productores.
        try {
            int n = 0;
            for (JsonNode p : jsonMapper.readTree(tmdbService.buscarPersonas(limpio)).path("results")) {
                String dep = p.path("known_for_department").asText("");
                if (!dep.equals("Directing") && !dep.equals("Writing") && !dep.equals("Production")) {
                    continue;
                }
                resultado.add(new CreadorRefDTO("TMDB", p.path("id").asText(""), p.path("name").asText(""),
                        dep.equals("Directing") ? "Director" : "Guionista / productor"));
                if (++n >= MAX_POR_FUENTE) {
                    break;
                }
            }
        } catch (RuntimeException e) {
            System.err.println("Error al buscar creadores en TMDB");
        }

        // Google Books: autores que aparecen en los libros encontrados.
        try {
            Map<String, String> autores = new LinkedHashMap<>();
            String buscado = limpio.toLowerCase();
            for (JsonNode libro : jsonMapper.readTree(googleBooksService.buscarLibrosPorAutor(limpio))
                    .path("items")) {
                for (JsonNode a : libro.path("volumeInfo").path("authors")) {
                    String nombre = a.asText("");
                    if (nombre.toLowerCase().contains(buscado)) {
                        autores.putIfAbsent(nombre.toLowerCase(), nombre);
                    }
                }
            }
            autores.values().stream().limit(MAX_POR_FUENTE)
                    .forEach(nombre -> resultado.add(new CreadorRefDTO("GOOGLE_BOOKS", nombre, nombre, "Autor")));
        } catch (RuntimeException e) {
            System.err.println("Error al buscar autores en Google Books");
        }

        // RAWG: desarrolladores.
        try {
            for (JsonNode d : jsonMapper.readTree(rawgService.buscarDesarrolladores(limpio)).path("results")) {
                String id = d.path("id").asText("");
                String nombre = d.path("name").asText("");
                if (!id.isBlank() && !nombre.isBlank()) {
                    resultado.add(new CreadorRefDTO("RAWG", id, nombre, "Desarrollador"));
                }
            }
        } catch (RuntimeException e) {
            System.err.println("Error al buscar desarrolladores en RAWG");
        }

        resultado.removeIf(c -> c.id().isBlank() || c.nombre().isBlank());
        return resultado;
    }
}