package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.dto.CreadorRelacionadoResponse;
import com.example.demo.entity.Creador;
import com.example.demo.entity.GeneroObra;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;
import com.example.demo.repository.CreadorRepository;
import com.example.demo.repository.ObraRepository;

/**
 * Pruebas de CreadorService.obtenerCreador y obtenerRelacionados (H3.3).
 *
 * Caja negra: creador inexistente, creador sin géneros, resultado ordenado por géneros
 * compartidos y limitado a 6.
 * Caja blanca: obras sin géneros, obra sin tipo, agrupación por creador y criterio de
 * desempate por número de proyectos.
 */
class CreadorServiceRelacionadosTest {

	private CreadorRepository creadores;
	private ObraRepository obras;
	private CreadorService servicio;

	@BeforeEach
	void preparar() {
		creadores = mock(CreadorRepository.class);
		obras = mock(ObraRepository.class);
		servicio = new CreadorService(creadores, obras);
	}

	private Creador creador(Long id, String nombre) {
		Creador c = new Creador();
		ReflectionTestUtils.setField(c, "id", id);
		c.setNombre(nombre);
		return c;
	}

	private Obra obra(Long id, Creador autor, TipoObra tipo, GeneroObra... generos) {
		Obra o = new Obra();
		o.setId(id);
		o.setTitulo("Obra " + id);
		o.setTipo(tipo);
		o.setCreador(autor);
		o.setGeneros(new HashSet<>(Set.of(generos)));
		return o;
	}

	@Test
	void obtenerCreadorDevuelveElCreador() {
		Creador c = creador(1L, "Ana");
		when(creadores.findById(1L)).thenReturn(Optional.of(c));

		assertSame(c, servicio.obtenerCreador(1L));
	}

	@Test
	void obtenerCreadorInexistenteLanzaExcepcion() {
		when(creadores.findById(1L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> servicio.obtenerCreador(1L));
	}

	@Test
	void relacionadosDeUnCreadorInexistenteLanzaExcepcion() {
		when(creadores.findById(1L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> servicio.obtenerRelacionados(1L));
	}

	@Test
	void sinGenerosPropiosNoSeConsultanLosOtrosCreadores() {
		Creador yo = creador(1L, "Yo");
		Obra sinGeneros = new Obra();
		sinGeneros.setId(10L);
		sinGeneros.setGeneros(null);
		when(creadores.findById(1L)).thenReturn(Optional.of(yo));
		when(obras.findByCreadorIdOrderByAnioAsc(1L)).thenReturn(List.of(sinGeneros));

		assertTrue(servicio.obtenerRelacionados(1L).isEmpty());
		verify(obras, never()).buscarObrasDeOtrosCreadoresPorGeneros(any(), any());
	}

	@Test
	void relacionadosSeOrdenanPorGenerosCompartidosYLuegoPorProyectos() {
		Creador yo = creador(1L, "Yo");
		Creador a = creador(2L, "A");
		Creador b = creador(3L, "B");
		Creador c = creador(4L, "C");
		when(creadores.findById(1L)).thenReturn(Optional.of(yo));
		when(obras.findByCreadorIdOrderByAnioAsc(1L)).thenReturn(List.of(
				obra(10L, yo, TipoObra.LIBRO, GeneroObra.FANTASIA, GeneroObra.DRAMA)));
		when(obras.buscarObrasDeOtrosCreadoresPorGeneros(any(), eq(1L))).thenReturn(List.of(
				// A comparte 1 género con 1 proyecto
				obra(20L, a, TipoObra.LIBRO, GeneroObra.FANTASIA, GeneroObra.TERROR),
				// B comparte 2 géneros
				obra(30L, b, TipoObra.LIBRO, GeneroObra.FANTASIA, GeneroObra.DRAMA),
				// C comparte 1 género pero con 2 proyectos (gana a A en el desempate)
				obra(40L, c, null, GeneroObra.DRAMA),
				obra(41L, c, TipoObra.SERIE, GeneroObra.DRAMA)));

		List<CreadorRelacionadoResponse> r = servicio.obtenerRelacionados(1L);

		assertEquals(List.of(3L, 4L, 2L), r.stream().map(CreadorRelacionadoResponse::id).toList());
		assertEquals(List.of("FANTASIA", "DRAMA"), r.get(0).generosCompartidos());
		assertEquals(2, r.get(1).proyectosCompartidos().size());
		assertEquals("", r.get(1).proyectosCompartidos().get(0).getTipo());
	}

	@Test
	void relacionadosSeLimitanASeis() {
		Creador yo = creador(1L, "Yo");
		when(creadores.findById(1L)).thenReturn(Optional.of(yo));
		when(obras.findByCreadorIdOrderByAnioAsc(1L))
				.thenReturn(List.of(obra(10L, yo, TipoObra.LIBRO, GeneroObra.FANTASIA)));
		List<Obra> candidatas = new java.util.ArrayList<>();
		for (long i = 2; i <= 9; i++) {
			candidatas.add(obra(100 + i, creador(i, "C" + i), TipoObra.LIBRO, GeneroObra.FANTASIA));
		}
		when(obras.buscarObrasDeOtrosCreadoresPorGeneros(any(), eq(1L))).thenReturn(candidatas);

		assertEquals(6, servicio.obtenerRelacionados(1L).size());
	}
}
