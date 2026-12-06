package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CacheBusquedaExternaTest {

	private Clock reloj;
	private CacheBusquedaExterna cache;

	@BeforeEach
	void preparar() {

		reloj = mock(Clock.class);

		cache = new CacheBusquedaExterna(3, Duration.ofMinutes(10), reloj);
	}

	@Test
	void debeRecuperarRespuestaGuardada() {

		cache.guardar("TMDB", "{\"results\":[]}");

		assertEquals("{\"results\":[]}", cache.obtener("TMDB").orElseThrow());
	}

	@Test
	void debeDevolverVacioSiNoExiste() {

		assertTrue(cache.obtener("RAWG").isEmpty());
	}

	@Test
	void debeEliminarRespuestaCaducada() {

		when(reloj.millis()).thenReturn(0L);

		cache.guardar("TMDB", "{}");

		when(reloj.millis()).thenReturn(600000L);

		assertTrue(cache.obtener("TMDB").isEmpty());
		assertEquals(0, cache.tamano());
	}

	@Test
	void debeConservarRespuestaAntesDeCaducar() {

		when(reloj.millis()).thenReturn(0L);

		cache.guardar("TMDB", "{}");

		when(reloj.millis()).thenReturn(599999L);

		assertTrue(cache.obtener("TMDB").isPresent());
	}

	@Test
	void debeRespetarCapacidadMaxima() {

		cache.guardar("A", "{}");
		cache.guardar("B", "{}");
		cache.guardar("C", "{}");
		cache.guardar("D", "{}");

		assertEquals(3, cache.tamano());
		assertTrue(cache.obtener("A").isEmpty());
	}

	@Test
	void debeConservarEntradasUtilizadasRecientemente() {

		cache.guardar("A", "{}");
		cache.guardar("B", "{}");
		cache.guardar("C", "{}");

		cache.obtener("A");

		cache.guardar("D", "{}");

		assertTrue(cache.obtener("A").isPresent());
		assertTrue(cache.obtener("B").isEmpty());
	}

	@Test
	void debeIgnorarRespuestasInvalidas() {

		cache.guardar("A", null);
		cache.guardar("B", "   ");
		cache.guardar(null, "{}");

		assertEquals(0, cache.tamano());
	}

	@Test
	void debeActualizarRespuestaExistente() {

		cache.guardar("A", "{\"valor\":1}");
		cache.guardar("A", "{\"valor\":2}");

		assertEquals(1, cache.tamano());

		assertEquals("{\"valor\":2}", cache.obtener("A").orElseThrow());
	}

	@Test
	void debePermitirLimpiarCache() {

		cache.guardar("A", "{}");

		cache.limpiar();

		assertEquals(0, cache.tamano());
	}

	@Test
	void debeRechazarCapacidadInvalida() {

		assertThrows(IllegalArgumentException.class, () -> new CacheBusquedaExterna(0, Duration.ofMinutes(10), reloj));
	}
}