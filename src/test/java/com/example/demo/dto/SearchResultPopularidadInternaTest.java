package com.example.demo.dto;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SearchResultPopularidadInternaTest {

	@Test
	void debeInicializarPopularidadInternaACero() {

		SearchResultDTO dto = new SearchResultDTO(null, "Harry Potter", "LIBRO");

		assertEquals(0L, dto.getPopularidadInterna());
	}

	@Test
	void debePermitirAsignarPopularidadInterna() {

		SearchResultDTO dto = new SearchResultDTO(1L, "Harry Potter", "LIBRO");

		dto.setPopularidadInterna(67L);

		assertEquals(67L, dto.getPopularidadInterna());
	}

	@Test
	void debeConvertirPopularidadInternaNulaACero() {

		SearchResultDTO dto = new SearchResultDTO(1L, "Harry Potter", "LIBRO");

		dto.setPopularidadInterna(null);

		assertEquals(0L, dto.getPopularidadInterna());
	}

	@Test
	void debeMantenerIndependientesAmbasPopularidades() {

		SearchResultDTO dto = new SearchResultDTO(1L, "Harry Potter", "LIBRO");

		dto.setPopularidad(1500.0);
		dto.setPopularidadInterna(67L);

		assertEquals(1500.0, dto.getPopularidad());
		assertEquals(67L, dto.getPopularidadInterna());
	}
}