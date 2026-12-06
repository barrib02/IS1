package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.demo.repository.PopularidadRepository;

@ExtendWith(MockitoExtension.class)
class PopularidadServiceTest {

	@Mock
	private PopularidadRepository popularidadRepository;

	@InjectMocks
	private PopularidadService popularidadService;

	@Test
	void debeRecuperarPopularidadDeVariasObras() {

		when(popularidadRepository.calcularPopularidad(List.of(1L, 2L)))
				.thenReturn(List.of(new Object[] { 1L, 67L }, new Object[] { 2L, 25L }));

		Map<Long, Long> resultado = popularidadService.calcularPopularidad(List.of(1L, 2L));

		assertEquals(2, resultado.size());
		assertEquals(67L, resultado.get(1L));
		assertEquals(25L, resultado.get(2L));

		verify(popularidadRepository).calcularPopularidad(List.of(1L, 2L));
	}

	@Test
	void debeAsignarCeroAObrasSinInteracciones() {

		when(popularidadRepository.calcularPopularidad(List.of(1L, 2L)))
				.thenReturn(List.<Object[]>of(new Object[] { 1L, 20L }));

		var resultado = popularidadService.calcularPopularidad(List.of(1L, 2L));

		assertEquals(20L, resultado.get(1L));
		assertEquals(0L, resultado.get(2L));
	}

	@Test
	void noDebeConsultarRepositorioConListaVacia() {

		var resultado = popularidadService.calcularPopularidad(List.of());

		assertTrue(resultado.isEmpty());

		verifyNoInteractions(popularidadRepository);
	}

	@Test
	void noDebeConsultarRepositorioConListaNula() {

		var resultado = popularidadService.calcularPopularidad(null);

		assertTrue(resultado.isEmpty());

		verifyNoInteractions(popularidadRepository);
	}

	@Test
	void debeEliminarIdentificadoresDuplicados() {

		when(popularidadRepository.calcularPopularidad(List.of(1L, 2L))).thenReturn(List.of());

		var resultado = popularidadService.calcularPopularidad(List.of(1L, 1L, 2L, 2L));

		assertEquals(2, resultado.size());

		verify(popularidadRepository).calcularPopularidad(List.of(1L, 2L));
	}

	@Test
	void debeIgnorarIdentificadoresNulos() {

		when(popularidadRepository.calcularPopularidad(List.of(1L))).thenReturn(List.of());

		var resultado = popularidadService.calcularPopularidad(Arrays.asList(null, 1L, null));

		assertEquals(1, resultado.size());
		assertEquals(0L, resultado.get(1L));

		verify(popularidadRepository).calcularPopularidad(List.of(1L));
	}

	@Test
	void noDebeConsultarRepositorioSiTodosLosIdsSonNulos() {

		var resultado = popularidadService.calcularPopularidad(Arrays.asList(null, null));

		assertTrue(resultado.isEmpty());

		verifyNoInteractions(popularidadRepository);
	}

	@Test
	void debeAsignarCeroSiNingunaObraTieneInteracciones() {

		when(popularidadRepository.calcularPopularidad(List.of(1L, 2L))).thenReturn(List.of());

		var resultado = popularidadService.calcularPopularidad(List.of(1L, 2L));

		assertEquals(2, resultado.size());
		assertEquals(0L, resultado.get(1L));
		assertEquals(0L, resultado.get(2L));
	}
}