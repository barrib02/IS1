package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import com.example.demo.dto.ReporteRequest;
import com.example.demo.dto.ReporteResponse;
import com.example.demo.dto.RevisionRequest;
import com.example.demo.entity.EstadoReporte;
import com.example.demo.service.ReporteService;

/**
 * Pruebas de ReporteController (H8.2).
 * Caja negra: cada endpoint llama al servicio con el usuario de la sesión.
 * Caja blanca: los tres manejadores de errores y el cuerpo opcional de las revisiones.
 */
class ReporteControllerTest {

	private ReporteService servicio;
	private Authentication auth;
	private ReporteController controller;

	@BeforeEach
	void preparar() {
		servicio = mock(ReporteService.class);
		auth = mock(Authentication.class);
		when(auth.getName()).thenReturn("a@a.com");
		controller = new ReporteController(servicio);
	}

	@Test
	void crearPasaElUsuarioDeLaSesionAlServicio() {
		ReporteRequest peticion = new ReporteRequest("RESENA", 1L, "SPAM", null);
		ReporteResponse respuesta = mock(ReporteResponse.class);
		when(servicio.crear("a@a.com", peticion)).thenReturn(respuesta);

		assertEquals(respuesta, controller.crear(peticion, auth));
	}

	@Test
	void listarPidePorDefectoLosReportesDelEstadoIndicado() {
		List<ReporteResponse> lista = List.of();
		when(servicio.listar("a@a.com", EstadoReporte.PENDIENTE)).thenReturn(lista);

		assertEquals(lista, controller.listar(EstadoReporte.PENDIENTE, auth));
	}

	@Test
	void eliminarContenidoConNotaLaPasaAlServicio() {
		controller.eliminarContenido(5L, new RevisionRequest("Incumple las normas"), auth);

		verify(servicio).eliminarContenido("a@a.com", 5L, "Incumple las normas");
	}

	@Test
	void eliminarContenidoSinCuerpoPasaUnaNotaNula() {
		controller.eliminarContenido(5L, null, auth);

		verify(servicio).eliminarContenido("a@a.com", 5L, null);
	}

	@Test
	void descartarConNotaLaPasaAlServicio() {
		controller.descartar(5L, new RevisionRequest("Es correcto"), auth);

		verify(servicio).descartar("a@a.com", 5L, "Es correcto");
	}

	@Test
	void descartarSinCuerpoPasaUnaNotaNula() {
		controller.descartar(5L, null, auth);

		verify(servicio).descartar("a@a.com", 5L, null);
	}

	@Test
	void losErroresSeConvierteEnElMensajeDeLaExcepcion() {
		assertEquals("datos", controller.datosIncorrectos(new IllegalArgumentException("datos")));
		assertEquals("permisos", controller.sinPermisos(new SecurityException("permisos")));
		assertEquals("no existe", controller.noEncontrado(new NoSuchElementException("no existe")));
	}
}
