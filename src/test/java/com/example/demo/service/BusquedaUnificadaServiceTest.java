
package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.AfterEach;

import com.example.demo.dto.SearchResultDTO;
import com.example.demo.dto.TmdbObraDTO;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class BusquedaUnificadaServiceTest {
	@Mock
	private ObraService obraService;

	@Mock
	private TmdbService tmdbService;

	@Mock
	private TmdbObraMapper tmdbObraMapper;

	@Mock
	private TmdbResultadoMapper tmdbResultadoMapper;

	@InjectMocks
	private BusquedaUnificadaService busquedaService;

	@Mock
	private GoogleBooksService googleBooksService;

	@Mock
	private RawgService rawgService;

	@Mock
	private PopularidadService popularidadService;
	@Spy
	private EjecutorBusquedaExterna ejecutor = new EjecutorBusquedaExterna();

	@AfterEach
	void cerrarEjecutor() {
		ejecutor.cerrar();
	}

	@Test
	void debeCombinarNeonYTMDBSinDuplicados() {

		// Oppenheimer ya está registrada en Neon.
		Obra oppenheimer = new Obra();
		oppenheimer.setId(62L);
		oppenheimer.setTitulo("Oppenheimer");
		oppenheimer.setTipo(TipoObra.PELICULA);
		oppenheimer.setFuenteApi("TMDB");
		oppenheimer.setIdExterno("872585");

		when(obraService.buscar("Oppenheimer", TipoObra.PELICULA)).thenReturn(List.of(oppenheimer));

		// TMDB devuelve la misma película y otra diferente.
		TmdbObraDTO repetida = new TmdbObraDTO();
		TmdbObraDTO nueva = new TmdbObraDTO();

		String jsonSimulado = """
				{
				    "results": [
				        {"id": 872585, "title": "Oppenheimer"},
				        {"id": 999999, "title": "Otra película"}
				    ]
				}
				""";

		when(tmdbService.buscarPeliculas("Oppenheimer")).thenReturn(jsonSimulado);

		when(tmdbObraMapper.convertirResultados(jsonSimulado, "PELICULA")).thenReturn(List.of(repetida, nueva));
		SearchResultDTO resultadoRepetido = new SearchResultDTO(null, "Oppenheimer", "PELICULA");
		resultadoRepetido.setFuenteApi("TMDB");
		resultadoRepetido.setIdExterno("872585");

		SearchResultDTO resultadoNuevo = new SearchResultDTO(null, "Otra película", "PELICULA");
		resultadoNuevo.setFuenteApi("TMDB");
		resultadoNuevo.setIdExterno("999999");

		when(tmdbResultadoMapper.convertir(repetida)).thenReturn(resultadoRepetido);

		when(tmdbResultadoMapper.convertir(nueva)).thenReturn(resultadoNuevo);

		// Ejecutamos la búsqueda unificada.
		List<SearchResultDTO> resultados = busquedaService.buscar("Oppenheimer", TipoObra.PELICULA);

		// Debe conservar la obra de Neon y añadir solo la nueva.
		assertEquals(2, resultados.size());
		assertEquals(62L, resultados.get(0).getId());
		assertEquals("999999", resultados.get(1).getIdExterno());

		// No debe consultar series si solo buscamos películas.
		verify(tmdbService, never()).buscarSeries(anyString());
	}

	@Test
	void noDebeConsultarTMDBSinTitulo() {

		// Simulamos una búsqueda sin texto.
		when(obraService.buscar(null, null)).thenReturn(List.of());

		List<SearchResultDTO> resultados = busquedaService.buscar(null, null);

		assertTrue(resultados.isEmpty());

		// Sin título, no realizamos llamadas externas.
		verifyNoInteractions(tmdbService, tmdbObraMapper, tmdbResultadoMapper);
	}

	@Test
	void debeBuscarPeliculasYSeriesSinFiltro() {

		when(obraService.buscar("Harry Potter", null)).thenReturn(List.of());

		when(tmdbService.buscarPeliculas("Harry Potter")).thenReturn("{\"results\":[]}");

		when(tmdbService.buscarSeries("Harry Potter")).thenReturn("{\"results\":[]}");

		when(tmdbObraMapper.convertirResultados("{\"results\":[]}", "PELICULA")).thenReturn(List.of());

		when(tmdbObraMapper.convertirResultados("{\"results\":[]}", "SERIE")).thenReturn(List.of());

		// Buscamos sin especificar tipo.
		busquedaService.buscar("Harry Potter", null);

		// Debe consultar ambas categorías.
		verify(tmdbService).buscarPeliculas("Harry Potter");
		verify(tmdbService).buscarSeries("Harry Potter");
	}

	@Test
	void noDebeConsultarTMDBParaLibros() {

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of());

		busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		// Google Books se integrará más adelante.
		verifyNoInteractions(tmdbService);
	}

	@Test
	void debeBuscarLibrosEnGoogleBooks() {

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "libro123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "imageLinks": {
				                    "thumbnail": "http://example.com/libro.jpg"
				                }
				            }
				        }
				    ]
				}
				""");

		List<SearchResultDTO> resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals(1, resultados.size());

		SearchResultDTO libro = resultados.get(0);

		assertEquals("GOOGLE_BOOKS", libro.getFuenteApi());
		assertEquals("libro123", libro.getIdExterno());
		assertEquals("LIBRO", libro.getTipo());
		assertEquals("Harry Potter", libro.getTitulo());
		assertEquals("https://example.com/libro.jpg", libro.getImagenUrl());

		assertNull(libro.getId());

		verifyNoInteractions(tmdbService, rawgService);
	}

	@Test
	void debeBuscarVideojuegosEnRawg() {

		when(obraService.buscar("Minecraft", TipoObra.VIDEOJUEGO)).thenReturn(List.of());

		when(rawgService.buscarVideojuegos("Minecraft")).thenReturn("""
				{
				    "results": [
				        {
				            "id": 12345,
				            "name": "Minecraft",
				            "background_image": "https://example.com/juego.jpg"
				        }
				    ]
				}
				""");

		List<SearchResultDTO> resultados = busquedaService.buscar("Minecraft", TipoObra.VIDEOJUEGO);

		assertEquals(1, resultados.size());

		SearchResultDTO juego = resultados.get(0);

		assertEquals("RAWG", juego.getFuenteApi());
		assertEquals("12345", juego.getIdExterno());
		assertEquals("VIDEOJUEGO", juego.getTipo());
		assertEquals("Minecraft", juego.getTitulo());
		assertEquals("https://example.com/juego.jpg", juego.getImagenUrl());

		assertNull(juego.getId());

		verifyNoInteractions(tmdbService, googleBooksService);
	}

	@Test
	void debeConsultarTodasLasApisSinFiltro() {

		when(obraService.buscar("Minecraft", null)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Minecraft")).thenReturn("{\"items\":[]}");

		when(rawgService.buscarVideojuegos("Minecraft")).thenReturn("{\"results\":[]}");

		when(tmdbService.buscarPeliculas("Minecraft")).thenReturn("{\"results\":[]}");

		when(tmdbService.buscarSeries("Minecraft")).thenReturn("{\"results\":[]}");

		when(tmdbObraMapper.convertirResultados("{\"results\":[]}", "PELICULA")).thenReturn(List.of());

		when(tmdbObraMapper.convertirResultados("{\"results\":[]}", "SERIE")).thenReturn(List.of());

		busquedaService.buscar("Minecraft", null);

		verify(googleBooksService).buscarLibros("Minecraft");
		verify(rawgService).buscarVideojuegos("Minecraft");
		verify(tmdbService).buscarPeliculas("Minecraft");
		verify(tmdbService).buscarSeries("Minecraft");
	}

	@Test
	void debeEvitarDuplicadosDeRawg() {

		Obra obra = new Obra();

		obra.setId(100L);
		obra.setTitulo("Minecraft");
		obra.setTipo(TipoObra.VIDEOJUEGO);
		obra.setFuenteApi("RAWG");
		obra.setIdExterno("12345");

		when(obraService.buscar("Minecraft", TipoObra.VIDEOJUEGO)).thenReturn(List.of(obra));

		when(rawgService.buscarVideojuegos("Minecraft")).thenReturn("""
				{
				    "results": [
				        {
				            "id": 12345,
				            "name": "Minecraft",
				            "background_image": "https://example.com/juego.jpg"
				        }
				    ]
				}
				""");

		List<SearchResultDTO> resultados = busquedaService.buscar("Minecraft", TipoObra.VIDEOJUEGO);

		assertEquals(1, resultados.size());
		assertEquals(100L, resultados.get(0).getId());
		assertEquals("12345", resultados.get(0).getIdExterno());

		assertEquals("https://example.com/juego.jpg", resultados.get(0).getImagenUrl());
	}

	@Test
	void debeConservarNeonSiFallaRawg() {

		Obra obra = new Obra();

		obra.setId(100L);
		obra.setTitulo("Minecraft");
		obra.setTipo(TipoObra.VIDEOJUEGO);
		obra.setFuenteApi("RAWG");
		obra.setIdExterno("12345");

		when(obraService.buscar("Minecraft", TipoObra.VIDEOJUEGO)).thenReturn(List.of(obra));

		when(rawgService.buscarVideojuegos("Minecraft"))
				.thenThrow(new org.springframework.web.client.RestClientException("RAWG no disponible"));

		List<SearchResultDTO> resultados = assertDoesNotThrow(
				() -> busquedaService.buscar("Minecraft", TipoObra.VIDEOJUEGO));

		assertEquals(1, resultados.size());
		assertEquals(100L, resultados.get(0).getId());
	}

	@Test
	void noDebeConsultarApisSinTitulo() {

		when(obraService.buscar(null, null)).thenReturn(List.of());

		busquedaService.buscar(null, null);

		verifyNoInteractions(tmdbService, googleBooksService, rawgService);
	}

	@Test
	void comprobacionRechazaTituloVacio() {

		assertThrows(IllegalArgumentException.class,
				() -> busquedaService.comprobarAntesDeRegistrar("", TipoObra.LIBRO));
	}

	@Test
	void comprobacionRechazaTipoVacio() {

		assertThrows(IllegalArgumentException.class,
				() -> busquedaService.comprobarAntesDeRegistrar("Harry Potter", null));
	}

	@Test
	void comprobacionPermiteContinuarSinCoincidencias() {

		when(obraService.buscar("Obra original de prueba", TipoObra.LIBRO)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Obra original de prueba")).thenReturn("{\"totalItems\":0,\"items\":[]}");

		List<SearchResultDTO> resultado = busquedaService.comprobarAntesDeRegistrar("Obra original de prueba",
				TipoObra.LIBRO);

		assertTrue(resultado.isEmpty());
	}

	@Test
	void comprobacionSeDetieneSiFallaLaApi() {

		when(obraService.buscar("Minecraft", TipoObra.VIDEOJUEGO)).thenReturn(List.of());

		when(rawgService.buscarVideojuegos("Minecraft")).thenThrow(new RuntimeException("API no disponible"));

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> busquedaService.comprobarAntesDeRegistrar("Minecraft", TipoObra.VIDEOJUEGO));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
	}

	@Test
	void comprobacionRechazaRespuestaVaciaTmdb() {

		when(tmdbService.buscarPeliculas("Prueba")).thenReturn("");

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> busquedaService.comprobarAntesDeRegistrar("Prueba", TipoObra.PELICULA));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
	}

	@Test
	void comprobacionRechazaRespuestaIncorrectaTmdb() {

		when(tmdbService.buscarPeliculas("Prueba")).thenReturn("{}");

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> busquedaService.comprobarAntesDeRegistrar("Prueba", TipoObra.PELICULA));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
	}

	@Test
	void comprobacionAceptaGoogleBooksSinResultados() {

		when(googleBooksService.buscarLibros("Prueba")).thenReturn("{\"totalItems\":0}");

		assertTrue(busquedaService.comprobarAntesDeRegistrar("Prueba", TipoObra.LIBRO).isEmpty());
	}

	@Test
	void comprobacionRechazaRespuestaIncorrectaGoogleBooks() {

		when(googleBooksService.buscarLibros("Prueba")).thenReturn("{\"totalItems\":5}");

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> busquedaService.comprobarAntesDeRegistrar("Prueba", TipoObra.LIBRO));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
	}

	@Test
	void comprobacionRechazaRespuestaIncorrectaRawg() {

		when(rawgService.buscarVideojuegos("Prueba")).thenReturn("{}");

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> busquedaService.comprobarAntesDeRegistrar("Prueba", TipoObra.VIDEOJUEGO));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
	}

	@Test
	void debeConservarIdiomaDeObraDeNeon() {

		Obra obra = new Obra();
		obra.setId(1L);
		obra.setTitulo("Don Quijote");
		obra.setTipo(TipoObra.LIBRO);
		obra.setIdioma("es");
		obra.setValidada(true);

		when(obraService.buscar(null, TipoObra.LIBRO)).thenReturn(List.of(obra));

		var resultados = busquedaService.buscar(null, TipoObra.LIBRO);

		assertEquals(1, resultados.size());
		assertEquals("es", resultados.get(0).getIdioma());
	}

	@Test
	void debeExtraerIdiomaDeGoogleBooks() {

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "en"
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals(1, resultados.size());
		assertEquals("en", resultados.get(0).getIdioma());
	}

	@Test
	void debePermitirLibroSinIdioma() {

		when(obraService.buscar("Libro", TipoObra.LIBRO)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Libro")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Libro"
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Libro", TipoObra.LIBRO);

		assertEquals(1, resultados.size());
		assertNull(resultados.get(0).getIdioma());
	}

	@Test
	void debeCompletarIdiomaDeReferenciaExistente() {

		Obra obra = new Obra();
		obra.setId(1L);
		obra.setTitulo("Harry Potter");
		obra.setTipo(TipoObra.LIBRO);
		obra.setFuenteApi("GOOGLE_BOOKS");
		obra.setIdExterno("123");

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of(obra));

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "en"
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals(1, resultados.size());
		assertEquals(1L, resultados.get(0).getId());
		assertEquals("en", resultados.get(0).getIdioma());
	}

	@Test
	void debeMantenerIdiomaConocidoDeNeon() {

		Obra obra = new Obra();
		obra.setId(1L);
		obra.setTitulo("Harry Potter");
		obra.setTipo(TipoObra.LIBRO);
		obra.setFuenteApi("GOOGLE_BOOKS");
		obra.setIdExterno("123");
		obra.setIdioma("es");

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of(obra));

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "en"
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals(1, resultados.size());
		assertEquals("es", resultados.get(0).getIdioma());
	}

	private Obra crearObraConIdioma(Long id, String titulo, TipoObra tipo, String idioma) {

		Obra obra = new Obra();

		obra.setId(id);
		obra.setTitulo(titulo);
		obra.setTipo(tipo);
		obra.setIdioma(idioma);
		obra.setValidada(true);

		return obra;
	}

	@Test
	void debePriorizarObrasEnEspanol() {

		Obra inglesa = crearObraConIdioma(1L, "English book", TipoObra.LIBRO, "en");

		Obra espanola = crearObraConIdioma(2L, "Libro español", TipoObra.LIBRO, "es");

		Obra francesa = crearObraConIdioma(3L, "Livre français", TipoObra.LIBRO, "fr");

		when(obraService.buscar(null, null)).thenReturn(List.of(inglesa, espanola, francesa));

		var resultados = busquedaService.buscar(null, null, null);

		assertEquals(3, resultados.size());
		assertEquals("es", resultados.get(0).getIdioma());
		assertEquals("en", resultados.get(1).getIdioma());
		assertEquals("fr", resultados.get(2).getIdioma());
	}

	@Test
	void debeFiltrarObrasEnEspanol() {

		Obra espanola = crearObraConIdioma(1L, "Libro español", TipoObra.LIBRO, "es");

		Obra inglesa = crearObraConIdioma(2L, "English book", TipoObra.LIBRO, "en");

		when(obraService.buscar(null, null)).thenReturn(List.of(espanola, inglesa));

		var resultados = busquedaService.buscar(null, null, "es");

		assertEquals(1, resultados.size());
		assertEquals("es", resultados.get(0).getIdioma());
	}

	@Test
	void debeFiltrarObrasEnIngles() {

		Obra espanola = crearObraConIdioma(1L, "Libro español", TipoObra.LIBRO, "es");

		Obra inglesa = crearObraConIdioma(2L, "English book", TipoObra.LIBRO, "en");

		when(obraService.buscar(null, null)).thenReturn(List.of(espanola, inglesa));

		var resultados = busquedaService.buscar(null, null, "en");

		assertEquals(1, resultados.size());
		assertEquals("en", resultados.get(0).getIdioma());
	}

	@Test
	void debeCombinarFiltroDeTipoEIdioma() {

		Obra espanola = crearObraConIdioma(1L, "Libro español", TipoObra.LIBRO, "es");

		Obra inglesa = crearObraConIdioma(2L, "English book", TipoObra.LIBRO, "en");

		when(obraService.buscar(null, TipoObra.LIBRO)).thenReturn(List.of(espanola, inglesa));

		var resultados = busquedaService.buscar(null, TipoObra.LIBRO, "en");

		assertEquals(1, resultados.size());
		assertEquals("LIBRO", resultados.get(0).getTipo());
		assertEquals("en", resultados.get(0).getIdioma());

		verify(obraService).buscar(null, TipoObra.LIBRO);
	}

	@Test
	void debeExcluirIdiomaDesconocidoAlFiltrar() {

		Obra desconocida = crearObraConIdioma(1L, "Videojuego", TipoObra.VIDEOJUEGO, null);

		when(obraService.buscar(null, null)).thenReturn(List.of(desconocida));

		var resultados = busquedaService.buscar(null, null, "es");

		assertTrue(resultados.isEmpty());
	}

	@Test
	void debeConservarIdiomaDesconocidoSinFiltro() {

		Obra desconocida = crearObraConIdioma(1L, "Videojuego", TipoObra.VIDEOJUEGO, null);

		Obra espanola = crearObraConIdioma(2L, "Libro español", TipoObra.LIBRO, "es");

		when(obraService.buscar(null, null)).thenReturn(List.of(desconocida, espanola));

		var resultados = busquedaService.buscar(null, null, "");

		assertEquals(2, resultados.size());
		assertEquals("es", resultados.get(0).getIdioma());
		assertNull(resultados.get(1).getIdioma());
	}

	@Test
	void debeNormalizarIdiomaSeleccionado() {

		Obra espanola = crearObraConIdioma(1L, "Libro español", TipoObra.LIBRO, "es");

		when(obraService.buscar(null, null)).thenReturn(List.of(espanola));

		var resultados = busquedaService.buscar(null, null, " ES ");

		assertEquals(1, resultados.size());
		assertEquals("es", resultados.get(0).getIdioma());
	}

	@Test
	void debeConsultarGoogleBooksConIdiomaSeleccionado() {

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Harry Potter", "es")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "es"
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO, "es");

		assertEquals(1, resultados.size());
		assertEquals("es", resultados.get(0).getIdioma());

		verify(googleBooksService).buscarLibros("Harry Potter", "es");
	}

	@Test
	void debeDescartarResultadosExternosDeOtroIdioma() {

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Harry Potter", "es")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "es"
				            }
				        },
				        {
				            "id": "456",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "en"
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO, "es");

		assertEquals(1, resultados.size());
		assertEquals("es", resultados.get(0).getIdioma());
	}

	@Test
	void debeExtraerPopularidadDeGoogleBooks() {

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "ratingsCount": 1500
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals(1, resultados.size());
		assertEquals(1500.0, resultados.get(0).getPopularidad());
	}

	@Test
	void debeExtraerPopularidadDeRawg() {

		when(obraService.buscar("Minecraft", TipoObra.VIDEOJUEGO)).thenReturn(List.of());

		when(rawgService.buscarVideojuegos("Minecraft")).thenReturn("""
				{
				    "results": [
				        {
				            "id": 123,
				            "name": "Minecraft",
				            "added": 8500
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Minecraft", TipoObra.VIDEOJUEGO);

		assertEquals(1, resultados.size());
		assertEquals(8500.0, resultados.get(0).getPopularidad());
	}

	@Test
	void debeCompletarPopularidadDeReferenciaExistente() {

		Obra obra = new Obra();

		obra.setId(1L);
		obra.setTitulo("Harry Potter");
		obra.setTipo(TipoObra.LIBRO);
		obra.setFuenteApi("GOOGLE_BOOKS");
		obra.setIdExterno("123");

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of(obra));

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "ratingsCount": 1500
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals(1, resultados.size());
		assertEquals(1L, resultados.get(0).getId());
		assertEquals(1500.0, resultados.get(0).getPopularidad());
	}

	@Test
	void debePriorizarCoincidenciaExacta() {

		Obra parcial = crearObraConIdioma(1L, "La casa de papel: El fenomeno", TipoObra.SERIE, "es");

		Obra exacta = crearObraConIdioma(2L, "La casa de papel", TipoObra.SERIE, "es");

		when(obraService.buscar("La casa de papel", TipoObra.SERIE)).thenReturn(List.of(parcial, exacta));

		var resultados = busquedaService.buscar("La casa de papel", TipoObra.SERIE);

		assertEquals(2, resultados.size());
		assertEquals("La casa de papel", resultados.get(0).getTitulo());
	}

	@Test
	void debeIgnorarMayusculasYTildesAlOrdenar() {

		Obra parcial = crearObraConIdioma(1L, "El fenomeno de la pelicula", TipoObra.PELICULA, "es");

		Obra exacta = crearObraConIdioma(2L, "El fenómeno", TipoObra.PELICULA, "es");

		when(obraService.buscar("EL FENOMENO", TipoObra.PELICULA)).thenReturn(List.of(parcial, exacta));

		var resultados = busquedaService.buscar("EL FENOMENO", TipoObra.PELICULA);

		assertEquals("El fenómeno", resultados.get(0).getTitulo());
	}

	@Test
	void debePriorizarTitulosQueComienzanPorLaBusqueda() {

		Obra contiene = crearObraConIdioma(1L, "El mundo de Harry Potter", TipoObra.LIBRO, "es");

		Obra comienza = crearObraConIdioma(2L, "Harry Potter y la piedra filosofal", TipoObra.LIBRO, "es");

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of(contiene, comienza));

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals(comienza.getTitulo(), resultados.get(0).getTitulo());
	}

	@Test
	void debePriorizarCoincidenciaCompletaSobreParcial() {

		Obra parcial = crearObraConIdioma(1L, "La casa azul", TipoObra.SERIE, "es");

		Obra completa = crearObraConIdioma(2L, "Documental sobre La casa de papel", TipoObra.SERIE, "es");

		when(obraService.buscar("La casa de papel", TipoObra.SERIE)).thenReturn(List.of(parcial, completa));

		var resultados = busquedaService.buscar("La casa de papel", TipoObra.SERIE);

		assertEquals(completa.getTitulo(), resultados.get(0).getTitulo());
	}

	@Test
	void debeOrdenarPorPopularidadCuandoCoincideLaSimilitud() {

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "es",
				                "ratingsCount": 10
				            }
				        },
				        {
				            "id": "456",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "es",
				                "ratingsCount": 1500
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals(2, resultados.size());
		assertEquals("456", resultados.get(0).getIdExterno());
	}

	@Test
	void debePermitirQueLaPopularidadCompenseLaSimilitud() {

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter ilustrado",
				                "language": "es",
				                "ratingsCount": 1500
				            }
				        },
				        {
				            "id": "456",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "es",
				                "ratingsCount": 10
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals("123", resultados.get(0).getIdExterno());
	}

	@Test
	void debeSituarPopularidadDesconocidaAlFinal() {

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "es"
				            }
				        },
				        {
				            "id": "456",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "es",
				                "ratingsCount": 10
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals("456", resultados.get(0).getIdExterno());
		assertNull(resultados.get(1).getPopularidad());
	}

	@Test
	void debePermitirQueLaSimilitudCompenseElIdioma() {

		Obra inglesa = crearObraConIdioma(1L, "Harry Potter", TipoObra.LIBRO, "en");

		Obra espanola = crearObraConIdioma(2L, "Harry Potter ilustrado", TipoObra.LIBRO, "es");

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of(inglesa, espanola));

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals(2, resultados.size());
		assertEquals("en", resultados.get(0).getIdioma());
		assertEquals("es", resultados.get(1).getIdioma());
	}

	@Test
	void debeNormalizarPopularidadEntreLibrosYVideojuegos() {

		when(obraService.buscar("Harry Potter", null)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "libro1",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "ratingsCount": 200
				            }
				        }
				    ]
				}
				""");

		when(rawgService.buscarVideojuegos("Harry Potter")).thenReturn("""
				{
				    "results": [
				        {
				            "id": 123,
				            "name": "Harry Potter",
				            "added": 500
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", null);

		assertEquals(2, resultados.size());
		assertEquals("LIBRO", resultados.get(0).getTipo());
		assertEquals("VIDEOJUEGO", resultados.get(1).getTipo());
	}

	@Test
	void debePermitirQueUnVideojuegoPopularAparezcaPrimero() {

		when(obraService.buscar("Minecraft", null)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Minecraft")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "libro1",
				            "volumeInfo": {
				                "title": "Minecraft",
				                "ratingsCount": 10
				            }
				        }
				    ]
				}
				""");

		when(rawgService.buscarVideojuegos("Minecraft")).thenReturn("""
				{
				    "results": [
				        {
				            "id": 123,
				            "name": "Minecraft",
				            "added": 8500
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Minecraft", null);

		assertEquals(2, resultados.size());
		assertEquals("VIDEOJUEGO", resultados.get(0).getTipo());
		assertEquals("LIBRO", resultados.get(1).getTipo());
	}

	@Test
	void debeNormalizarPopularidadEntreSeriesYLibros() {

		when(obraService.buscar("Breaking Bad", null)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Breaking Bad")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "libro1",
				            "volumeInfo": {
				                "title": "Breaking Bad",
				                "ratingsCount": 200
				            }
				        }
				    ]
				}
				""");

		String json = "{\"results\":[]}";

		TmdbObraDTO serie = new TmdbObraDTO();

		SearchResultDTO resultadoSerie = new SearchResultDTO(null, "Breaking Bad", "SERIE");

		resultadoSerie.setFuenteApi("TMDB");
		resultadoSerie.setIdExterno("1396");
		resultadoSerie.setPopularidad(100.0);

		when(tmdbService.buscarSeries("Breaking Bad")).thenReturn(json);

		when(tmdbObraMapper.convertirResultados(json, "SERIE")).thenReturn(List.of(serie));

		when(tmdbResultadoMapper.convertir(serie)).thenReturn(resultadoSerie);

		var resultados = busquedaService.buscar("Breaking Bad", null);

		assertEquals(2, resultados.size());

		// Ambos tienen la misma popularidad normalizada.
		// Se conserva el orden inicial en caso de empate.
		assertEquals("LIBRO", resultados.get(0).getTipo());
		assertEquals("SERIE", resultados.get(1).getTipo());
	}

	@Test
	void debeAceptarPopularidadIgualACero() {

		when(obraService.buscar("Minecraft", TipoObra.VIDEOJUEGO)).thenReturn(List.of());

		when(rawgService.buscarVideojuegos("Minecraft")).thenReturn("""
				{
				    "results": [
				        {
				            "id": 123,
				            "name": "Minecraft",
				            "added": 0
				        }
				    ]
				}
				""");

		var resultados = assertDoesNotThrow(() -> busquedaService.buscar("Minecraft", TipoObra.VIDEOJUEGO));

		assertEquals(1, resultados.size());
		assertEquals(0.0, resultados.get(0).getPopularidad());
	}

	@Test
	void debeTratarPopularidadNegativaComoDesconocidaAlOrdenar() {

		when(obraService.buscar("Minecraft", TipoObra.VIDEOJUEGO)).thenReturn(List.of());

		when(rawgService.buscarVideojuegos("Minecraft")).thenReturn("""
				{
				    "results": [
				        {
				            "id": 123,
				            "name": "Minecraft",
				            "added": -100
				        },
				        {
				            "id": 456,
				            "name": "Minecraft",
				            "added": 10
				        }
				    ]
				}
				""");

		var resultados = assertDoesNotThrow(() -> busquedaService.buscar("Minecraft", TipoObra.VIDEOJUEGO));

		assertEquals(2, resultados.size());
		assertEquals("456", resultados.get(0).getIdExterno());
		assertEquals("123", resultados.get(1).getIdExterno());
	}

	@Test
	void debeRespetarFiltroDeIdiomaAunqueOtraObraSeaMasPopular() {

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of());

		when(googleBooksService.buscarLibros("Harry Potter", "es")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "en",
				                "ratingsCount": 100000
				            }
				        },
				        {
				            "id": "456",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "es",
				                "ratingsCount": 1
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO, "es");

		assertEquals(1, resultados.size());
		assertEquals("456", resultados.get(0).getIdExterno());
		assertEquals("es", resultados.get(0).getIdioma());
	}

	@Test
	void debeCompletarPopularidadInternaDeObraRegistrada() {

		Obra obra = crearObraConIdioma(1L, "Harry Potter", TipoObra.LIBRO, "es");

		when(obraService.buscar(null, TipoObra.LIBRO)).thenReturn(List.of(obra));

		when(popularidadService.calcularPopularidad(List.of(1L))).thenReturn(Map.of(1L, 67L));

		var resultados = busquedaService.buscar(null, TipoObra.LIBRO);

		assertEquals(1, resultados.size());
		assertEquals(67L, resultados.get(0).getPopularidadInterna());
	}

	@Test
	void debeConsultarPopularidadInternaEnUnaSolaLlamada() {

		Obra libro = crearObraConIdioma(1L, "Harry Potter", TipoObra.LIBRO, "es");

		Obra pelicula = crearObraConIdioma(2L, "Harry Potter", TipoObra.PELICULA, "es");

		when(obraService.buscar(null, null)).thenReturn(List.of(libro, pelicula));

		when(popularidadService.calcularPopularidad(List.of(1L, 2L))).thenReturn(Map.of(1L, 20L, 2L, 50L));

		var resultados = busquedaService.buscar(null, null);

		assertEquals(2, resultados.size());

		assertEquals(2L, resultados.get(0).getId());
		assertEquals(50L, resultados.get(0).getPopularidadInterna());

		assertEquals(1L, resultados.get(1).getId());
		assertEquals(20L, resultados.get(1).getPopularidadInterna());
		verify(popularidadService, times(1)).calcularPopularidad(List.of(1L, 2L));

		verifyNoMoreInteractions(popularidadService);
	}

	@Test
	void debeMantenerPopularidadInternaCeroSinInteracciones() {

		Obra obra = crearObraConIdioma(1L, "Harry Potter", TipoObra.LIBRO, "es");

		when(obraService.buscar(null, TipoObra.LIBRO)).thenReturn(List.of(obra));

		when(popularidadService.calcularPopularidad(List.of(1L))).thenReturn(Map.of());

		var resultados = busquedaService.buscar(null, TipoObra.LIBRO);

		assertEquals(1, resultados.size());
		assertEquals(0L, resultados.get(0).getPopularidadInterna());
	}

	@Test
	void noDebeConsultarPopularidadInternaDeObrasNoRegistradas() {

		when(obraService.buscar("Minecraft", TipoObra.VIDEOJUEGO)).thenReturn(List.of());

		when(rawgService.buscarVideojuegos("Minecraft")).thenReturn("""
				{
				    "results": [
				        {
				            "id": 123,
				            "name": "Minecraft",
				            "added": 8500
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Minecraft", TipoObra.VIDEOJUEGO);

		assertEquals(1, resultados.size());
		assertNull(resultados.get(0).getId());
		assertEquals(0L, resultados.get(0).getPopularidadInterna());

		verifyNoInteractions(popularidadService);
	}

	@Test
	void debeConsultarPopularidadInternaDespuesDeFiltrarIdioma() {

		Obra espanola = crearObraConIdioma(1L, "Libro español", TipoObra.LIBRO, "es");

		Obra inglesa = crearObraConIdioma(2L, "English book", TipoObra.LIBRO, "en");

		when(obraService.buscar(null, TipoObra.LIBRO)).thenReturn(List.of(espanola, inglesa));

		when(popularidadService.calcularPopularidad(List.of(1L))).thenReturn(Map.of(1L, 30L));

		var resultados = busquedaService.buscar(null, TipoObra.LIBRO, "es");

		assertEquals(1, resultados.size());
		assertEquals(1L, resultados.get(0).getId());
		assertEquals(30L, resultados.get(0).getPopularidadInterna());

		verify(popularidadService).calcularPopularidad(List.of(1L));

		verifyNoMoreInteractions(popularidadService);
	}

	@Test
	void debeOrdenarPorPopularidadInterna() {

		Obra primera = crearObraConIdioma(1L, "Harry Potter", TipoObra.LIBRO, "es");

		Obra segunda = crearObraConIdioma(2L, "Harry Potter", TipoObra.LIBRO, "es");

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of(primera, segunda));

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("{\"totalItems\":0}");

		when(popularidadService.calcularPopularidad(List.of(1L, 2L))).thenReturn(Map.of(1L, 5L, 2L, 100L));

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals(2, resultados.size());
		assertEquals(2L, resultados.get(0).getId());
		assertEquals(1L, resultados.get(1).getId());
	}

	@Test
	void debePermitirQueUnaObraInternaSupereAUnaExterna() {

		Obra interna = crearObraConIdioma(1L, "Aventuras", TipoObra.LIBRO, "es");

		when(obraService.buscar("Aventuras", TipoObra.LIBRO)).thenReturn(List.of(interna));

		when(popularidadService.calcularPopularidad(List.of(1L))).thenReturn(Map.of(1L, 100L));

		when(googleBooksService.buscarLibros("Aventuras")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Aventuras",
				                "language": "es",
				                "ratingsCount": 20
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Aventuras", TipoObra.LIBRO);

		assertEquals(2, resultados.size());
		assertEquals(1L, resultados.get(0).getId());
		assertEquals("123", resultados.get(1).getIdExterno());
	}

	@Test
	void debeMantenerInfluenciaDePopularidadExterna() {

		Obra interna = crearObraConIdioma(1L, "Aventuras", TipoObra.LIBRO, "es");

		when(obraService.buscar("Aventuras", TipoObra.LIBRO)).thenReturn(List.of(interna));

		when(popularidadService.calcularPopularidad(List.of(1L))).thenReturn(Map.of(1L, 5L));

		when(googleBooksService.buscarLibros("Aventuras")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Aventuras",
				                "language": "es",
				                "ratingsCount": 5000
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Aventuras", TipoObra.LIBRO);

		assertEquals(2, resultados.size());
		assertEquals("123", resultados.get(0).getIdExterno());
		assertEquals(1L, resultados.get(1).getId());
	}

	@Test
	void debeCombinarPopularidadInternaYExterna() {

		Obra registrada = crearObraConIdioma(1L, "Harry Potter", TipoObra.LIBRO, "es");

		registrada.setFuenteApi("GOOGLE_BOOKS");
		registrada.setIdExterno("123");

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of(registrada));

		when(popularidadService.calcularPopularidad(List.of(1L))).thenReturn(Map.of(1L, 100L));

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("""
				{
				    "items": [
				        {
				            "id": "123",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "es",
				                "ratingsCount": 100
				            }
				        },
				        {
				            "id": "456",
				            "volumeInfo": {
				                "title": "Harry Potter",
				                "language": "es",
				                "ratingsCount": 1000
				            }
				        }
				    ]
				}
				""");

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		assertEquals(2, resultados.size());
		assertEquals(1L, resultados.get(0).getId());
		assertEquals("123", resultados.get(0).getIdExterno());
		assertEquals(100.0, resultados.get(0).getPopularidad());
		assertEquals(100L, resultados.get(0).getPopularidadInterna());
	}

	@Test
	void debeActualizarPopularidadInternaEnCadaBusqueda() {

		Obra primera = crearObraConIdioma(1L, "Aventuras", TipoObra.LIBRO, "es");

		Obra segunda = crearObraConIdioma(2L, "Aventuras", TipoObra.LIBRO, "es");

		when(obraService.buscar(null, TipoObra.LIBRO)).thenReturn(List.of(primera, segunda));

		when(popularidadService.calcularPopularidad(List.of(1L, 2L))).thenReturn(Map.of(1L, 100L, 2L, 10L))
				.thenReturn(Map.of(1L, 5L, 2L, 100L));

		var primeraBusqueda = busquedaService.buscar(null, TipoObra.LIBRO);

		var segundaBusqueda = busquedaService.buscar(null, TipoObra.LIBRO);

		assertEquals(1L, primeraBusqueda.get(0).getId());
		assertEquals(2L, segundaBusqueda.get(0).getId());

		verify(popularidadService, times(2)).calcularPopularidad(List.of(1L, 2L));
	}

	@Test
	void debeRespetarIdiomaFrenteAPopularidadInterna() {

		Obra inglesa = crearObraConIdioma(1L, "Harry Potter", TipoObra.LIBRO, "en");

		Obra espanola = crearObraConIdioma(2L, "Harry Potter", TipoObra.LIBRO, "es");

		when(obraService.buscar(null, TipoObra.LIBRO)).thenReturn(List.of(inglesa, espanola));

		when(popularidadService.calcularPopularidad(List.of(2L))).thenReturn(Map.of(2L, 0L));

		var resultados = busquedaService.buscar(null, TipoObra.LIBRO, "es");

		assertEquals(1, resultados.size());
		assertEquals(2L, resultados.get(0).getId());
		assertEquals("es", resultados.get(0).getIdioma());

		verify(popularidadService).calcularPopularidad(List.of(2L));

		verifyNoMoreInteractions(popularidadService);
	}

	@Test
	void noDebeConsultarPopularidadAlComprobarDuplicados() {

		Obra obra = crearObraConIdioma(1L, "Harry Potter", TipoObra.LIBRO, "es");

		when(obraService.buscar("Harry Potter", TipoObra.LIBRO)).thenReturn(List.of(obra));

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("{\"totalItems\":0}");

		var resultados = busquedaService.comprobarAntesDeRegistrar("Harry Potter", TipoObra.LIBRO);

		assertEquals(1, resultados.size());
		assertEquals(1L, resultados.get(0).getId());

		verifyNoInteractions(popularidadService);
	}

	@Test
	void debeMostrarPeliculaTraducidaAunqueSuIdiomaOriginalSeaIngles() {

		String json = "{\"results\":[]}";

		TmdbObraDTO pelicula = new TmdbObraDTO();

		SearchResultDTO traducida = new SearchResultDTO(null, "Harry Potter y la piedra filosofal", "PELICULA");

		traducida.setFuenteApi("TMDB");
		traducida.setIdExterno("671");
		traducida.setIdioma("en");

		when(obraService.buscar("Harry Potter", TipoObra.PELICULA)).thenReturn(List.of());

		when(tmdbService.buscarPeliculas("Harry Potter")).thenReturn(json);

		when(tmdbObraMapper.convertirResultados(json, "PELICULA")).thenReturn(List.of(pelicula));

		when(tmdbResultadoMapper.convertir(pelicula)).thenReturn(traducida);

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.PELICULA, "es");

		assertEquals(1, resultados.size());

		assertEquals("Harry Potter y la piedra filosofal", resultados.get(0).getTitulo());

		assertEquals("en", resultados.get(0).getIdioma());

		verify(tmdbService).buscarPeliculas("Harry Potter");
	}

	@Test
	void debeSolicitarPeliculasEnInglesATmdb() {

		String json = "{\"results\":[]}";

		TmdbObraDTO pelicula = new TmdbObraDTO();

		SearchResultDTO traducida = new SearchResultDTO(null, "Harry Potter and the Philosopher's Stone", "PELICULA");

		traducida.setFuenteApi("TMDB");
		traducida.setIdExterno("671");
		traducida.setIdioma("en");

		when(obraService.buscar("Harry Potter", TipoObra.PELICULA)).thenReturn(List.of());

		when(tmdbService.buscarPeliculas("Harry Potter", "en")).thenReturn(json);

		when(tmdbObraMapper.convertirResultados(json, "PELICULA")).thenReturn(List.of(pelicula));

		when(tmdbResultadoMapper.convertir(pelicula)).thenReturn(traducida);

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.PELICULA, "en");

		assertEquals(1, resultados.size());

		assertEquals("Harry Potter and the Philosopher's Stone", resultados.get(0).getTitulo());

		verify(tmdbService).buscarPeliculas("Harry Potter", "en");
		verify(tmdbService, never()).buscarPeliculas(anyString());
	}

	@Test
	void debeMostrarSerieTraducidaAunqueSuIdiomaOriginalSeaEspanol() {

		String json = "{\"results\":[]}";

		TmdbObraDTO serie = new TmdbObraDTO();

		SearchResultDTO traducida = new SearchResultDTO(null, "Money Heist", "SERIE");

		traducida.setFuenteApi("TMDB");
		traducida.setIdExterno("71446");
		traducida.setIdioma("es");

		when(obraService.buscar("La casa de papel", TipoObra.SERIE)).thenReturn(List.of());

		when(tmdbService.buscarSeries("La casa de papel", "en")).thenReturn(json);

		when(tmdbObraMapper.convertirResultados(json, "SERIE")).thenReturn(List.of(serie));

		when(tmdbResultadoMapper.convertir(serie)).thenReturn(traducida);

		var resultados = busquedaService.buscar("La casa de papel", TipoObra.SERIE, "en");

		assertEquals(1, resultados.size());
		assertEquals("Money Heist", resultados.get(0).getTitulo());
		assertEquals("es", resultados.get(0).getIdioma());

		verify(tmdbService).buscarSeries("La casa de papel", "en");
	}

	@Test
	void debeSolicitarSeriesEnEspanolATmdb() {

		String json = "{\"results\":[]}";

		TmdbObraDTO serie = new TmdbObraDTO();

		SearchResultDTO traducida = new SearchResultDTO(null, "Breaking Bad", "SERIE");

		traducida.setFuenteApi("TMDB");
		traducida.setIdExterno("1396");
		traducida.setIdioma("en");

		when(obraService.buscar("Breaking Bad", TipoObra.SERIE)).thenReturn(List.of());

		when(tmdbService.buscarSeries("Breaking Bad")).thenReturn(json);

		when(tmdbObraMapper.convertirResultados(json, "SERIE")).thenReturn(List.of(serie));

		when(tmdbResultadoMapper.convertir(serie)).thenReturn(traducida);

		var resultados = busquedaService.buscar("Breaking Bad", TipoObra.SERIE, "es");

		assertEquals(1, resultados.size());
		assertEquals("Breaking Bad", resultados.get(0).getTitulo());

		verify(tmdbService).buscarSeries("Breaking Bad");
	}

	@Test
	void debeActualizarTituloTraducidoSinPerderReferenciaDeNeon() {

		Obra registrada = crearObraConIdioma(62L, "Harry Potter y la piedra filosofal", TipoObra.PELICULA, "en");

		registrada.setFuenteApi("TMDB");
		registrada.setIdExterno("671");

		String json = "{\"results\":[]}";

		TmdbObraDTO pelicula = new TmdbObraDTO();

		SearchResultDTO traducida = new SearchResultDTO(null, "Harry Potter and the Philosopher's Stone", "PELICULA");

		traducida.setFuenteApi("TMDB");
		traducida.setIdExterno("671");
		traducida.setIdioma("en");
		traducida.setPopularidad(100.0);

		when(obraService.buscar("Harry Potter", TipoObra.PELICULA)).thenReturn(List.of(registrada));

		when(tmdbService.buscarPeliculas("Harry Potter", "en")).thenReturn(json);

		when(tmdbObraMapper.convertirResultados(json, "PELICULA")).thenReturn(List.of(pelicula));

		when(tmdbResultadoMapper.convertir(pelicula)).thenReturn(traducida);

		when(popularidadService.calcularPopularidad(List.of(62L))).thenReturn(Map.of(62L, 30L));

		var resultados = busquedaService.buscar("Harry Potter", TipoObra.PELICULA, "en");

		assertEquals(1, resultados.size());

		SearchResultDTO resultado = resultados.get(0);

		assertEquals(62L, resultado.getId());
		assertEquals("671", resultado.getIdExterno());

		assertEquals("Harry Potter and the Philosopher's Stone", resultado.getTitulo());

		assertEquals("en", resultado.getIdioma());
		assertEquals(100.0, resultado.getPopularidad());
		assertEquals(30L, resultado.getPopularidadInterna());

		// El título almacenado en la entidad no debe modificarse.
		assertEquals("Harry Potter y la piedra filosofal", registrada.getTitulo());
	}

	@Test
	void debeReutilizarRespuestaExternaEnBusquedasRepetidas() {

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("{\"totalItems\":0}");

		busquedaService.buscar("Harry Potter", TipoObra.LIBRO);
		busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		verify(googleBooksService, times(1)).buscarLibros("Harry Potter");

		verify(obraService, times(2)).buscar("Harry Potter", TipoObra.LIBRO);
	}

	@Test
	void debeSepararCachePorTitulo() {

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("{\"totalItems\":0}");

		when(googleBooksService.buscarLibros("El Hobbit")).thenReturn("{\"totalItems\":0}");

		busquedaService.buscar("Harry Potter", TipoObra.LIBRO);
		busquedaService.buscar("El Hobbit", TipoObra.LIBRO);

		verify(googleBooksService).buscarLibros("Harry Potter");
		verify(googleBooksService).buscarLibros("El Hobbit");
	}

	@Test
	void debeSepararCachePorIdioma() {

		when(googleBooksService.buscarLibros("Harry Potter", "es")).thenReturn("{\"totalItems\":0}");

		when(googleBooksService.buscarLibros("Harry Potter", "en")).thenReturn("{\"totalItems\":0}");

		busquedaService.buscar("Harry Potter", TipoObra.LIBRO, "es");

		busquedaService.buscar("Harry Potter", TipoObra.LIBRO, "en");

		verify(googleBooksService).buscarLibros("Harry Potter", "es");

		verify(googleBooksService).buscarLibros("Harry Potter", "en");
	}

	@Test
	void noDebeGuardarErroresDeApiEnCache() {

		when(googleBooksService.buscarLibros("Harry Potter")).thenThrow(new RuntimeException("Error temporal"))
				.thenReturn("{\"totalItems\":0}");

		busquedaService.buscar("Harry Potter", TipoObra.LIBRO);
		busquedaService.buscar("Harry Potter", TipoObra.LIBRO);
		busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		verify(googleBooksService, times(2)).buscarLibros("Harry Potter");
	}

	@Test
	void comprobacionDeDuplicadosDebeIgnorarCache() {

		when(googleBooksService.buscarLibros("Harry Potter")).thenReturn("{\"totalItems\":0}");

		busquedaService.buscar("Harry Potter", TipoObra.LIBRO);

		busquedaService.comprobarAntesDeRegistrar("Harry Potter", TipoObra.LIBRO);

		verify(googleBooksService, times(2)).buscarLibros("Harry Potter");
	}

}
