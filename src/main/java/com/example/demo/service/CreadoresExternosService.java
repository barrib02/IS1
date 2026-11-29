package com.example.demo.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.CreadorExternoResponse;
import com.example.demo.dto.CreadorRefDTO;
import com.example.demo.dto.CreadorRelacionadoExterno;
import com.example.demo.dto.SearchResultDTO;
import com.example.demo.entity.TipoObra;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

// Creadores de obras externas. Todo se calcula al momento con las APIs; no se guarda nada en Neon.
// Relacionados = creadores cuyas obras comparten géneros con las de este creador.
@Service
public class CreadoresExternosService {

    private static final int MAX_OBRAS = 20;
    private static final int MAX_RELACIONADOS = 6;

    private final TmdbService tmdbService;
    private final GoogleBooksService googleBooksService;
    private final RawgService rawgService;
    private final TmdbGeneroMapper generoMapper;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    private static class Acum {
        String id;
        String nombre;
        String foto;
        Set<String> generos = new TreeSet<>();
        Map<String, SearchResultDTO> proyectos = new LinkedHashMap<>();
    }

    public CreadoresExternosService(TmdbService tmdbService, GoogleBooksService googleBooksService,
            RawgService rawgService, TmdbGeneroMapper generoMapper) {
        this.tmdbService = tmdbService;
        this.googleBooksService = googleBooksService;
        this.rawgService = rawgService;
        this.generoMapper = generoMapper;
    }

    // ============ Creadores de una obra ============
    public List<CreadorRefDTO> deObra(String fuenteApi, String idExterno, TipoObra tipo) {
        if (fuenteApi == null || idExterno == null || idExterno.isBlank() || tipo == null) {
            throw new IllegalArgumentException("Faltan datos para buscar el creador");
        }
        try {
            List<CreadorRefDTO> lista = new ArrayList<>();
            if ("TMDB".equals(fuenteApi) && tipo == TipoObra.PELICULA) {
                for (JsonNode c : json(tmdbService.obtenerCreditosPelicula(idExterno)).path("crew")) {
                    if ("Director".equals(c.path("job").asText("")) && !contiene(lista, c.path("id").asText(""))) {
                        lista.add(new CreadorRefDTO("TMDB", c.path("id").asText(""), c.path("name").asText(""),
                                "Director"));
                    }
                }
            } else if ("TMDB".equals(fuenteApi) && tipo == TipoObra.SERIE) {
                for (JsonNode c : json(tmdbService.obtenerSerie(idExterno)).path("created_by")) {
                    lista.add(new CreadorRefDTO("TMDB", c.path("id").asText(""), c.path("name").asText(""),
                            "Creador"));
                }
            } else if ("GOOGLE_BOOKS".equals(fuenteApi) && tipo == TipoObra.LIBRO) {
                for (JsonNode a : json(googleBooksService.obtenerLibro(idExterno)).path("volumeInfo")
                        .path("authors")) {
                    String nombre = a.asText("");
                    if (!nombre.isBlank()) {
                        lista.add(new CreadorRefDTO("GOOGLE_BOOKS", nombre, nombre, "Autor"));
                    }
                }
            } else if ("RAWG".equals(fuenteApi) && tipo == TipoObra.VIDEOJUEGO) {
                for (JsonNode d : json(rawgService.obtenerVideojuego(idExterno)).path("developers")) {
                    lista.add(new CreadorRefDTO("RAWG", d.path("id").asText(""), d.path("name").asText(""),
                            "Desarrollador"));
                }
            } else {
                throw new IllegalArgumentException("La API de origen no corresponde al tipo de obra");
            }
            lista.removeIf(c -> c.id().isBlank() || c.nombre().isBlank());
            return lista;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se ha podido consultar el creador");
        }
    }

    private boolean contiene(List<CreadorRefDTO> lista, String id) {
        return lista.stream().anyMatch(c -> c.id().equals(id));
    }

    // ============ Ficha de un creador ============
    public CreadorExternoResponse ficha(String fuente, String id) {
        if (fuente == null || id == null || id.isBlank()) {
            throw new IllegalArgumentException("Faltan datos para buscar el creador");
        }
        try {
            return switch (fuente) {
            case "TMDB" -> fichaTmdb(id);
            case "GOOGLE_BOOKS" -> fichaLibros(id);
            case "RAWG" -> fichaRawg(id);
            default -> throw new IllegalArgumentException("Fuente no válida");
            };
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se ha podido cargar el creador");
        }
    }

    // ---------- TMDB: directores y creadores de series ----------
    private CreadorExternoResponse fichaTmdb(String id) {
        JsonNode persona = json(tmdbService.obtenerPersona(id));
        String nombre = persona.path("name").asText("");
        if (nombre.isBlank()) {
            throw new IllegalArgumentException("Creador no encontrado");
        }
        String biografia = persona.path("biography").asText("");

        // Obras: primero como director/creador; si no hay, como reparto.
        JsonNode creditos = json(tmdbService.obtenerCreditosPersona(id));
        Map<String, JsonNode> unicas = new LinkedHashMap<>();
        for (JsonNode c : creditos.path("crew")) {
            String job = c.path("job").asText("");
            if (job.equals("Director") || job.equals("Creator")) {
                unicas.putIfAbsent(c.path("media_type").asText("") + ":" + c.path("id").asText(""), c);
            }
        }
        if (unicas.isEmpty()) {
            for (JsonNode c : creditos.path("cast")) {
                unicas.putIfAbsent(c.path("media_type").asText("") + ":" + c.path("id").asText(""), c);
            }
        }
        List<JsonNode> ordenadas = new ArrayList<>(unicas.values());
        ordenadas.removeIf(n -> !n.path("media_type").asText("").equals("movie")
                && !n.path("media_type").asText("").equals("tv"));
        ordenadas.sort(Comparator.comparingDouble((JsonNode n) -> n.path("popularity").asDouble(0)).reversed());

        List<SearchResultDTO> obras = new ArrayList<>();
        Map<Integer, Integer> conteoGeneros = new HashMap<>();
        for (JsonNode n : ordenadas.stream().limit(MAX_OBRAS).toList()) {
            boolean pelicula = n.path("media_type").asText("").equals("movie");
            String titulo = n.path(pelicula ? "title" : "name").asText("");
            if (titulo.isBlank()) {
                continue;
            }
            obras.add(dtoTmdb(n.path("id").asText(""), titulo, pelicula ? TipoObra.PELICULA : TipoObra.SERIE,
                    n.path("poster_path").asText(""), null));
            for (JsonNode g : n.path("genre_ids")) {
                conteoGeneros.merge(g.asInt(), 1, Integer::sum);
            }
        }

        // Los 3 géneros más frecuentes de su obra.
        List<Integer> top = conteoGeneros.entrySet().stream()
                .sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed()).limit(3)
                .map(Map.Entry::getKey).toList();
        Set<String> propios = new TreeSet<>(
                generoMapper.convertirGeneros(top).stream().map(Enum::name).toList());

        Map<String, Acum> acum = new LinkedHashMap<>();
        if (!top.isEmpty()) {
            String filtro = String.join("|", top.stream().map(String::valueOf).toList());
            int revisadas = 0;
            for (JsonNode peli : json(tmdbService.obtenerPeliculasPorGenero(filtro)).path("results")) {
                if (revisadas++ >= 8) {
                    break;
                }
                List<Integer> gids = new ArrayList<>();
                for (JsonNode g : peli.path("genre_ids")) {
                    gids.add(g.asInt());
                }
                List<String> compartidos = generoMapper.convertirGeneros(gids).stream().map(Enum::name)
                        .filter(propios::contains).sorted().toList();
                String peliId = peli.path("id").asText("");
                String titulo = peli.path("title").asText("");
                if (compartidos.isEmpty() || peliId.isBlank() || titulo.isBlank()) {
                    continue;
                }
                JsonNode equipo;
                try {
                    equipo = json(tmdbService.obtenerCreditosPelicula(peliId)).path("crew");
                } catch (RuntimeException e) {
                    continue;
                }
                SearchResultDTO proyecto = dtoTmdb(peliId, titulo, TipoObra.PELICULA,
                        peli.path("poster_path").asText(""), compartidos);
                for (JsonNode c : equipo) {
                    String directorId = c.path("id").asText("");
                    if (!"Director".equals(c.path("job").asText("")) || directorId.equals(id)) {
                        continue;
                    }
                    String foto = c.path("profile_path").asText("");
                    acumular(acum, directorId, directorId, c.path("name").asText(""),
                            foto.isBlank() || "null".equals(foto) ? null
                                    : "https://image.tmdb.org/t/p/w185" + foto,
                            compartidos, proyecto, "PELICULA:" + peliId);
                }
            }
        }

        String foto = persona.path("profile_path").asText("");
        return new CreadorExternoResponse("TMDB", id, nombre,
                foto.isBlank() || "null".equals(foto) ? null : "https://image.tmdb.org/t/p/w342" + foto,
                biografia.isBlank() ? null : biografia, obras, aRelacionados("TMDB", acum));
    }

    private SearchResultDTO dtoTmdb(String id, String titulo, TipoObra tipo, String poster,
            List<String> compartidos) {
        SearchResultDTO dto = new SearchResultDTO(null, titulo, tipo.name());
        dto.setFuenteApi("TMDB");
        dto.setIdExterno(id);
        if (!poster.isBlank() && !"null".equals(poster)) {
            dto.setImagenUrl("https://image.tmdb.org/t/p/w342" + poster);
        }
        dto.setGenerosCompartidos(compartidos);
        return dto;
    }

    // ---------- Google Books: autores (el "id" es su nombre) ----------
    private CreadorExternoResponse fichaLibros(String nombre) {
        Map<String, SearchResultDTO> obras = new LinkedHashMap<>();
        Map<String, Integer> conteoTemas = new HashMap<>();
        for (JsonNode libro : json(googleBooksService.buscarLibrosPorAutor(nombre)).path("items")) {
            SearchResultDTO dto = dtoLibro(libro);
            if (dto == null || obras.containsKey(dto.getIdExterno())) {
                continue;
            }
            obras.put(dto.getIdExterno(), dto);
            dto.getGenerosCompartidos().forEach(t -> conteoTemas.merge(t, 1, Integer::sum));
        }

        List<String> top = conteoTemas.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(2)
                .map(Map.Entry::getKey).toList();

        Map<String, Acum> acum = new LinkedHashMap<>();
        for (String tema : top) {
            try {
                for (JsonNode libro : json(googleBooksService.buscarLibrosPorTematica("\"" + tema + "\""))
                        .path("items")) {
                    SearchResultDTO proyecto = dtoLibro(libro);
                    if (proyecto == null) {
                        continue;
                    }
                    proyecto.setGenerosCompartidos(List.of(tema));
                    for (JsonNode a : libro.path("volumeInfo").path("authors")) {
                        String autor = a.asText("");
                        if (autor.isBlank() || autor.equalsIgnoreCase(nombre)) {
                            continue;
                        }
                        acumular(acum, autor.toLowerCase(), autor, autor, null, List.of(tema), proyecto,
                                proyecto.getIdExterno());
                    }
                }
            } catch (RuntimeException ignorado) {
                // Si un tema falla, seguimos con el siguiente.
            }
        }

        return new CreadorExternoResponse("GOOGLE_BOOKS", nombre, nombre, null, null,
                obras.values().stream().limit(MAX_OBRAS).toList(), aRelacionados("GOOGLE_BOOKS", acum));
    }

    private SearchResultDTO dtoLibro(JsonNode libro) {
        JsonNode info = libro.path("volumeInfo");
        String id = libro.path("id").asText("");
        String titulo = info.path("title").asText("");
        if (id.isBlank() || titulo.isBlank()) {
            return null;
        }
        SearchResultDTO dto = new SearchResultDTO(null, titulo, TipoObra.LIBRO.name());
        dto.setFuenteApi("GOOGLE_BOOKS");
        dto.setIdExterno(id);
        String portada = info.path("imageLinks").path("thumbnail").asText("");
        if (!portada.isBlank()) {
            dto.setImagenUrl(portada.replaceFirst("^http:", "https:"));
        }
        List<String> temas = new ArrayList<>();
        for (JsonNode c : info.path("categories")) {
            String[] partes = c.asText("").split("/");
            String tema = (partes.length > 1 ? partes[1] : partes[0]).trim();
            if (!tema.isBlank() && !temas.contains(tema)) {
                temas.add(tema);
            }
        }
        dto.setGenerosCompartidos(temas);
        return dto;
    }

    // ---------- RAWG: desarrolladores ----------
    private CreadorExternoResponse fichaRawg(String id) {
        JsonNode dev = json(rawgService.obtenerDesarrollador(id));
        String nombre = dev.path("name").asText("");
        if (nombre.isBlank()) {
            throw new IllegalArgumentException("Creador no encontrado");
        }
        String descripcion = dev.path("description").asText("").replaceAll("<[^>]*>", " ").trim();
        String foto = dev.path("image_background").asText("");

        List<SearchResultDTO> obras = new ArrayList<>();
        Map<String, Integer> conteo = new HashMap<>(); // slug -> nº de juegos
        Map<String, String> nombres = new HashMap<>(); // slug -> nombre
        for (JsonNode juego : json(rawgService.obtenerVideojuegosPorDesarrollador(id)).path("results")) {
            SearchResultDTO dto = dtoJuego(juego, null);
            if (dto == null) {
                continue;
            }
            List<String> generos = new ArrayList<>();
            for (JsonNode g : juego.path("genres")) {
                generos.add(g.path("name").asText(""));
                conteo.merge(g.path("slug").asText(""), 1, Integer::sum);
                nombres.put(g.path("slug").asText(""), g.path("name").asText(""));
            }
            dto.setGenerosCompartidos(generos);
            obras.add(dto);
        }

        List<String> top = conteo.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(2)
                .map(Map.Entry::getKey).filter(s -> !s.isBlank()).toList();
        Set<String> propios = new TreeSet<>();
        top.forEach(s -> propios.add(nombres.get(s)));

        Map<String, Acum> acum = new LinkedHashMap<>();
        Set<String> vistos = new TreeSet<>();
        for (String slug : top) {
            int revisados = 0;
            try {
                for (JsonNode juego : json(rawgService.obtenerVideojuegosPorGenero(slug)).path("results")) {
                    if (revisados++ >= 4) {
                        break;
                    }
                    String juegoId = juego.path("id").asText("");
                    if (juegoId.isBlank() || !vistos.add(juegoId)) {
                        continue;
                    }
                    JsonNode ficha;
                    try {
                        ficha = json(rawgService.obtenerVideojuego(juegoId));
                    } catch (RuntimeException e) {
                        continue;
                    }
                    List<String> compartidos = new ArrayList<>();
                    for (JsonNode g : ficha.path("genres")) {
                        String n = g.path("name").asText("");
                        if (propios.contains(n)) {
                            compartidos.add(n);
                        }
                    }
                    SearchResultDTO proyecto = dtoJuego(ficha, compartidos);
                    if (proyecto == null || compartidos.isEmpty()) {
                        continue;
                    }
                    for (JsonNode d : ficha.path("developers")) {
                        String devId = d.path("id").asText("");
                        if (devId.isBlank() || devId.equals(id)) {
                            continue;
                        }
                        acumular(acum, devId, devId, d.path("name").asText(""), null, compartidos, proyecto,
                                juegoId);
                    }
                }
            } catch (RuntimeException ignorado) {
                // Si un género falla, seguimos con el siguiente.
            }
        }

        return new CreadorExternoResponse("RAWG", id, nombre,
                foto.startsWith("http") ? foto.replaceFirst("^http:", "https:") : null,
                descripcion.isBlank() ? null : descripcion, obras.stream().limit(MAX_OBRAS).toList(),
                aRelacionados("RAWG", acum));
    }

    private SearchResultDTO dtoJuego(JsonNode juego, List<String> compartidos) {
        String id = juego.path("id").asText("");
        String titulo = juego.path("name").asText("");
        if (id.isBlank() || titulo.isBlank()) {
            return null;
        }
        SearchResultDTO dto = new SearchResultDTO(null, titulo, TipoObra.VIDEOJUEGO.name());
        dto.setFuenteApi("RAWG");
        dto.setIdExterno(id);
        String portada = juego.path("background_image").asText("");
        if (!portada.isBlank() && !"null".equals(portada)) {
            dto.setImagenUrl(portada.replaceFirst("^http:", "https:"));
        }
        dto.setGenerosCompartidos(compartidos);
        return dto;
    }

    // ============ Auxiliares ============
    private JsonNode json(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalStateException("Respuesta vacía de la API");
        }
        return jsonMapper.readTree(texto);
    }

    private void acumular(Map<String, Acum> mapa, String clave, String id, String nombre, String foto,
            Collection<String> generos, SearchResultDTO proyecto, String claveProyecto) {
        if (id == null || id.isBlank() || nombre == null || nombre.isBlank()) {
            return;
        }
        Acum a = mapa.computeIfAbsent(clave, k -> {
            Acum nuevo = new Acum();
            nuevo.id = id;
            nuevo.nombre = nombre;
            nuevo.foto = foto;
            return nuevo;
        });
        a.generos.addAll(generos);
        a.proyectos.putIfAbsent(claveProyecto, proyecto);
    }

    // Los que más géneros y proyectos comparten, primero.
    private List<CreadorRelacionadoExterno> aRelacionados(String fuente, Map<String, Acum> mapa) {
        return mapa.values().stream()
                .sorted(Comparator.comparingInt((Acum a) -> a.generos.size())
                        .thenComparingInt(a -> a.proyectos.size()).reversed())
                .limit(MAX_RELACIONADOS)
                .map(a -> new CreadorRelacionadoExterno(fuente, a.id, a.nombre, a.foto, List.copyOf(a.generos),
                        List.copyOf(a.proyectos.values())))
                .toList();
    }
}