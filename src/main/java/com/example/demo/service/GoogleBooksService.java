package com.example.demo.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import com.example.demo.config.RestClientExternoFactory;

@Service
public class GoogleBooksService {

	private final RestClient restClient;
	private final String apiKey;

	@Autowired
	public GoogleBooksService(@Value("${googlebooks.base-url}") String baseUrl,
			@Value("${GOOGLE_BOOKS_API_KEY}") String apiKey) {
		this.restClient = RestClientExternoFactory.crear(baseUrl);
		this.apiKey = apiKey;
	}

	// Constructor utilizado en las pruebas unitarias.
	GoogleBooksService(String apiKey, RestClient restClient) {
		this.apiKey = apiKey;
		this.restClient = restClient;
	}

	// Busca libros sin aplicar un filtro de idioma.
	public String buscarLibros(String titulo) {
		return buscarLibros(titulo, null);
	}

	// Busca libros permitiendo filtrar por idioma.
	public String buscarLibros(String titulo, String idioma) {
		return restClient.get().uri(uriBuilder -> {

			uriBuilder.path("/volumes").queryParam("q", "intitle:" + titulo).queryParam("printType", "books");

			if (idioma != null && !idioma.isBlank()) {
				uriBuilder.queryParam("langRestrict", idioma);
			}

			return uriBuilder.queryParam("key", apiKey).build();
		}).retrieve().body(String.class);
	}

	public String obtenerLibro(String idExterno) {
		return restClient.get()
				.uri(uriBuilder -> uriBuilder.path("/volumes/{id}").queryParam("key", apiKey).build(idExterno))
				.retrieve().body(String.class);
	}

	// Obtiene recomendaciones de libros en español.
	public String obtenerLibrosRecomendados() {
		return buscarLibrosPorTematica("fiction");
	}

	// Obtiene libros de una temática determinada.
	public String buscarLibrosPorTematica(String tematica) {
		return restClient.get()
				.uri(uriBuilder -> uriBuilder.path("/volumes").queryParam("q", "subject:" + tematica)
						.queryParam("printType", "books").queryParam("langRestrict", "es").queryParam("maxResults", 10)
						.queryParam("key", apiKey).build())
				.retrieve().body(String.class);
	}

	// Libros de un autor.
	public String buscarLibrosPorAutor(String autor) {
		return restClient.get()
				.uri(uriBuilder -> uriBuilder.path("/volumes").queryParam("q", "inauthor:\"" + autor + "\"")
						.queryParam("printType", "books").queryParam("maxResults", 20).queryParam("key", apiKey)
						.build())
				.retrieve().body(String.class);
	}
}