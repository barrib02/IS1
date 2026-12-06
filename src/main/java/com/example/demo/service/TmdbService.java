
package com.example.demo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.demo.config.RestClientExternoFactory;

@Service
public class TmdbService {

	private final RestClient restClient;
	private final String apiKey;

	@Autowired
	public TmdbService(@Value("${tmdb.api-key}") String apiKey, @Value("${tmdb.base-url}") String baseUrl) {

		this.apiKey = apiKey;

		this.restClient = RestClientExternoFactory.crear(baseUrl);
	}

	// Constructor para pruebas unitarias con JUnit y Mockito.
	TmdbService(String apiKey, RestClient restClient) {
		this.apiKey = apiKey;
		this.restClient = restClient;
	}

	// Busca películas en español por defecto.
	public String buscarPeliculas(String titulo) {
		return buscarPeliculas(titulo, "es");
	}

	// Busca películas en el idioma seleccionado.
	public String buscarPeliculas(String titulo, String idioma) {

		return restClient.get()
				.uri(uriBuilder -> uriBuilder.path("/search/movie").queryParam("api_key", apiKey)
						.queryParam("query", titulo).queryParam("language", idiomaTmdb(idioma)).build())
				.retrieve().body(String.class);
	}

	// Busca series en español por defecto.
	public String buscarSeries(String titulo) {
		return buscarSeries(titulo, "es");
	}

	// Busca series en el idioma seleccionado.
	public String buscarSeries(String titulo, String idioma) {

		return restClient.get()
				.uri(uriBuilder -> uriBuilder.path("/search/tv").queryParam("api_key", apiKey)
						.queryParam("query", titulo).queryParam("language", idiomaTmdb(idioma)).build())
				.retrieve().body(String.class);
	}

	// Convierte el idioma al formato utilizado por TMDB.
	private String idiomaTmdb(String idioma) {

		if ("en".equalsIgnoreCase(idioma)) {
			return "en-US";
		}

		return "es-ES";
	}

	/**
	 * Obtiene los detalles de una película desde TMDB.
	 */
	public String obtenerPelicula(String idExterno) {
		return obtenerPelicula(idExterno, "es");
	}

	public String obtenerPelicula(String idExterno, String idioma) {

		return restClient.get().uri(uriBuilder -> uriBuilder.path("/movie/{id}").queryParam("api_key", apiKey)
				.queryParam("language", idiomaTmdb(idioma)).build(idExterno)).retrieve().body(String.class);
	}

	public String obtenerSerie(String idExterno) {
		return obtenerSerie(idExterno, "es");
	}

	public String obtenerSerie(String idExterno, String idioma) {

		return restClient.get().uri(uriBuilder -> uriBuilder.path("/tv/{id}").queryParam("api_key", apiKey)
				.queryParam("language", idiomaTmdb(idioma)).build(idExterno)).retrieve().body(String.class);
	}

	// Obtiene los episodios de una temporada concreta.
	public String obtenerTemporada(String idExterno, int temporada) {

		return restClient.get().uri(uriBuilder -> uriBuilder.path("/tv/{id}/season/{temporada}")
				.queryParam("api_key", apiKey).queryParam("language", "es-ES").build(idExterno, temporada)).retrieve()
				.body(String.class);
	}

	/**
	 * Consulta las plataformas donde se puede ver una película. TMDB devuelve la
	 * disponibilidad organizada por países.
	 */
	public String obtenerPlataformasPelicula(String idExterno) {

		return restClient.get().uri(uriBuilder -> uriBuilder.path("/movie/{id}/watch/providers")
				.queryParam("api_key", apiKey).build(idExterno)).retrieve().body(String.class);
	}

	/**
	 * Consulta las plataformas donde se puede ver una serie. TMDB devuelve la
	 * disponibilidad organizada por países.
	 */
	public String obtenerPlataformasSerie(String idExterno) {

		return restClient.get().uri(uriBuilder -> uriBuilder.path("/tv/{id}/watch/providers")
				.queryParam("api_key", apiKey).build(idExterno)).retrieve().body(String.class);
	}

	// Obtiene películas populares.
	public String obtenerPeliculasPopulares() {
		return restClient.get()
				.uri(uriBuilder -> uriBuilder.path("/movie/popular").queryParam("api_key", apiKey)
						.queryParam("language", "es-ES").queryParam("region", "ES").build())
				.retrieve().body(String.class);
	}

	// Obtiene series populares.
	public String obtenerSeriesPopulares() {
		return restClient.get().uri(uriBuilder -> uriBuilder.path("/tv/popular").queryParam("api_key", apiKey)
				.queryParam("language", "es-ES").build()).retrieve().body(String.class);
	}

	// Obtiene películas de un género determinado.
	public String obtenerPeliculasPorGenero(String genero) {
		return restClient.get()
				.uri(uriBuilder -> uriBuilder.path("/discover/movie").queryParam("api_key", apiKey)
						.queryParam("language", "es-ES").queryParam("region", "ES").queryParam("with_genres", genero)
						.queryParam("sort_by", "popularity.desc").build())
				.retrieve().body(String.class);
	}

	// Obtiene series de un género determinado.
	public String obtenerSeriesPorGenero(String genero) {
		return restClient.get()
				.uri(uriBuilder -> uriBuilder.path("/discover/tv").queryParam("api_key", apiKey)
						.queryParam("language", "es-ES").queryParam("with_genres", genero)
						.queryParam("sort_by", "popularity.desc").build())
				.retrieve().body(String.class);
	}

	// Créditos (reparto y equipo) de una película.
	public String obtenerCreditosPelicula(String idExterno) {
		return restClient.get().uri(uriBuilder -> uriBuilder.path("/movie/{id}/credits").queryParam("api_key", apiKey)
				.queryParam("language", "es-ES").build(idExterno)).retrieve().body(String.class);
	}

	// Ficha de una persona (director, creador...).
	public String obtenerPersona(String idExterno) {
		return restClient.get().uri(uriBuilder -> uriBuilder.path("/person/{id}").queryParam("api_key", apiKey)
				.queryParam("language", "es-ES").build(idExterno)).retrieve().body(String.class);
	}

	// Películas y series en las que ha participado una persona.
	public String obtenerCreditosPersona(String idExterno) {
		return restClient.get().uri(uriBuilder -> uriBuilder.path("/person/{id}/combined_credits")
				.queryParam("api_key", apiKey).queryParam("language", "es-ES").build(idExterno)).retrieve()
				.body(String.class);
	}

	// Busca personas (directores, creadores...) por nombre.
	public String buscarPersonas(String nombre) {
		return restClient.get()
				.uri(uriBuilder -> uriBuilder.path("/search/person").queryParam("api_key", apiKey)
						.queryParam("query", nombre).queryParam("language", "es-ES").build())
				.retrieve().body(String.class);
	}

}
