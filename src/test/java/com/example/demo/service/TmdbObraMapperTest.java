package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

class TmdbObraMapperTest {

	private TmdbObraMapper mapper;

	@BeforeEach
	void preparar() {
		mapper = new TmdbObraMapper(new ObjectMapper(), new TmdbGeneroMapper());
	}

	@Test
	void debeObtenerIdiomaOriginalDePelicula() {

		String json = """
				{
				    "results": [
				        {
				            "id": 671,
				            "title": "Harry Potter",
				            "original_language": "en"
				        }
				    ]
				}
				""";

		var obras = mapper.convertirResultados(json, "PELICULA");

		assertEquals(1, obras.size());
		assertEquals("en", obras.get(0).getIdioma());
	}

	@Test
	void debeObtenerIdiomaOriginalDeSerie() {

		String json = """
				{
				    "results": [
				        {
				            "id": 1,
				            "name": "La casa de papel",
				            "original_language": "es"
				        }
				    ]
				}
				""";

		var obras = mapper.convertirResultados(json, "SERIE");

		assertEquals(1, obras.size());
		assertEquals("es", obras.get(0).getIdioma());
	}

	@Test
	void debeMantenerIdiomaNuloSiNoExiste() {

		String json = """
				{
				    "results": [
				        {
				            "id": 1,
				            "title": "Pelicula de prueba"
				        }
				    ]
				}
				""";

		var obras = mapper.convertirResultados(json, "PELICULA");

		assertNull(obras.get(0).getIdioma());
	}

	@Test
	void debeMantenerIdiomaNuloSiEstaVacio() {

		String json = """
				{
				    "results": [
				        {
				            "id": 1,
				            "title": "Pelicula de prueba",
				            "original_language": ""
				        }
				    ]
				}
				""";

		var obras = mapper.convertirResultados(json, "PELICULA");

		assertNull(obras.get(0).getIdioma());
	}

	@Test
	void debeMantenerIdiomaNuloSiTmdbDevuelveNull() {

		String json = """
				{
				    "results": [
				        {
				            "id": 1,
				            "title": "Pelicula de prueba",
				            "original_language": null
				        }
				    ]
				}
				""";

		var obras = mapper.convertirResultados(json, "PELICULA");

		assertNull(obras.get(0).getIdioma());
	}

	@Test
	void debeExtraerPopularidadDePelicula() {

		String json = """
				{
				    "results": [
				        {
				            "id": 123,
				            "title": "Oppenheimer",
				            "popularity": 85.75
				        }
				    ]
				}
				""";

		var obras = new TmdbObraMapper(new tools.jackson.databind.ObjectMapper(), new TmdbGeneroMapper())
				.convertirResultados(json, "PELICULA");

		assertEquals(85.75, obras.get(0).getPopularidad());
	}

	@Test
	void debeExtraerPopularidadDeSerie() {

		String json = """
				{
				    "results": [
				        {
				            "id": 456,
				            "name": "La casa de papel",
				            "popularity": 120.5
				        }
				    ]
				}
				""";

		var obras = new TmdbObraMapper(new tools.jackson.databind.ObjectMapper(), new TmdbGeneroMapper())
				.convertirResultados(json, "SERIE");

		assertEquals(120.5, obras.get(0).getPopularidad());
	}

	@Test
	void debePermitirPopularidadDesconocida() {

		String json = """
				{
				    "results": [
				        {
				            "id": 123,
				            "title": "Pelicula"
				        }
				    ]
				}
				""";

		var obras = new TmdbObraMapper(new tools.jackson.databind.ObjectMapper(), new TmdbGeneroMapper())
				.convertirResultados(json, "PELICULA");

		assertNull(obras.get(0).getPopularidad());
	}
}