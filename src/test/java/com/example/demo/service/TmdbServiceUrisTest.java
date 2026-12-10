package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Pruebas de TmdbService: comprueba la dirección (ruta y parámetros) que construye cada
 * método para consultar TMDB. Las pruebas de TmdbServiceTest solo verificaban que se
 * devolvía la respuesta; estas ejecutan además la construcción de la URL.
 *
 * Caja negra: para cada operación, la ruta y los parámetros esperados por la API de TMDB.
 * Caja blanca: el parámetro de idioma (es-ES por defecto, en-US si se pide inglés),
 * y los métodos con región o con orden.
 */
class TmdbServiceUrisTest {

	private RestClient.RequestHeadersUriSpec<?> peticion;
	private TmdbService servicio;

	@BeforeEach
	@SuppressWarnings({ "unchecked", "rawtypes" })
	void preparar() {
		RestClient restClient = mock(RestClient.class);
		peticion = mock(RestClient.RequestHeadersUriSpec.class);
		RestClient.RequestHeadersSpec<?> siguiente = mock(RestClient.RequestHeadersSpec.class);
		RestClient.ResponseSpec respuesta = mock(RestClient.ResponseSpec.class);

		when(restClient.get()).thenReturn((RestClient.RequestHeadersUriSpec) peticion);
		when(peticion.uri(any(Function.class))).thenReturn((RestClient.RequestHeadersSpec) siguiente);
		when(siguiente.retrieve()).thenReturn(respuesta);
		when(respuesta.body(String.class)).thenReturn("{}");

		servicio = new TmdbService("clave", restClient);
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private URI uri() {
		ArgumentCaptor<Function<UriBuilder, URI>> captor = ArgumentCaptor.forClass((Class) Function.class);
		verify(peticion).uri(captor.capture());
		return captor.getValue().apply(UriComponentsBuilder.fromUriString("https://api.themoviedb.org/3"));
	}

	private void comprobar(URI uri, String ruta, String... fragmentosDeConsulta) {
		assertEquals("/3" + ruta, uri.getPath());
		assertTrue(uri.getQuery().contains("api_key=clave"), uri.getQuery());
		for (String f : fragmentosDeConsulta) {
			assertTrue(uri.getQuery().contains(f), "Falta " + f + " en " + uri.getQuery());
		}
	}

	@Test
	void buscarPeliculasUsaSearchMovie() {
		servicio.buscarPeliculas("dune");
		comprobar(uri(), "/search/movie", "query=dune", "language=es-ES");
	}

	@Test
	void buscarSeriesEnInglesUsaSearchTvConIdiomaIngles() {
		servicio.buscarSeries("dark", "en");
		comprobar(uri(), "/search/tv", "query=dark", "language=en-US");
	}

	@Test
	void obtenerPeliculaUsaElIdEnLaRuta() {
		servicio.obtenerPelicula("671");
		comprobar(uri(), "/movie/671", "language=es-ES");
	}

	@Test
	void obtenerSerieEnInglesUsaElIdEnLaRuta() {
		servicio.obtenerSerie("1399", "en");
		comprobar(uri(), "/tv/1399", "language=en-US");
	}

	@Test
	void obtenerPlataformasDePeliculaYSerie() {
		servicio.obtenerPlataformasPelicula("5");
		comprobar(uri(), "/movie/5/watch/providers");
	}

	@Test
	void obtenerPlataformasDeSerie() {
		servicio.obtenerPlataformasSerie("6");
		comprobar(uri(), "/tv/6/watch/providers");
	}

	@Test
	void peliculasPopularesUsanLaRegionEspana() {
		servicio.obtenerPeliculasPopulares();
		comprobar(uri(), "/movie/popular", "language=es-ES", "region=ES");
	}

	@Test
	void seriesPopulares() {
		servicio.obtenerSeriesPopulares();
		comprobar(uri(), "/tv/popular", "language=es-ES");
	}

	@Test
	void peliculasPorGeneroOrdenanPorPopularidad() {
		servicio.obtenerPeliculasPorGenero("28");
		comprobar(uri(), "/discover/movie", "with_genres=28", "sort_by=popularity.desc", "region=ES");
	}

	@Test
	void seriesPorGeneroOrdenanPorPopularidad() {
		servicio.obtenerSeriesPorGenero("18");
		comprobar(uri(), "/discover/tv", "with_genres=18", "sort_by=popularity.desc");
	}

	@Test
	void creditosDePelicula() {
		servicio.obtenerCreditosPelicula("671");
		comprobar(uri(), "/movie/671/credits", "language=es-ES");
	}

	@Test
	void fichaDeUnaPersona() {
		servicio.obtenerPersona("12");
		comprobar(uri(), "/person/12", "language=es-ES");
	}

	@Test
	void creditosDeUnaPersona() {
		servicio.obtenerCreditosPersona("12");
		comprobar(uri(), "/person/12/combined_credits", "language=es-ES");
	}

	@Test
	void buscarPersonasPorNombre() {
		servicio.buscarPersonas("nolan");
		comprobar(uri(), "/search/person", "query=nolan", "language=es-ES");
	}
}
