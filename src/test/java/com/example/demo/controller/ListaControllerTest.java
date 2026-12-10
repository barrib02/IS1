package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import com.example.demo.dto.ListaConObraResponse;
import com.example.demo.dto.ListaDetalleResponse;
import com.example.demo.dto.ListaRequest;
import com.example.demo.dto.ListaResponse;
import com.example.demo.service.ListaService;

/**
 * Pruebas de ListaController (H1.6 y H1.7).
 * Caja negra: crear, ver, modificar, eliminar listas y añadir o quitar obras.
 * Caja blanca: el manejador de errores y los endpoints de listas públicas y búsqueda.
 */
class ListaControllerTest {

	private ListaService servicio;
	private Authentication auth;
	private ListaController controller;

	@BeforeEach
	void preparar() {
		servicio = mock(ListaService.class);
		auth = mock(Authentication.class);
		when(auth.getName()).thenReturn("a@a.com");
		controller = new ListaController(servicio);
	}

	private ListaRequest peticion() {
		ListaRequest r = new ListaRequest();
		r.setNombre("Favoritas");
		r.setDescripcion("Mis pelis");
		r.setPublica(true);
		return r;
	}

	@Test
	void crearPasaLosDatosDelFormularioAlServicio() {
		ListaResponse r = mock(ListaResponse.class);
		when(servicio.crear("a@a.com", "Favoritas", "Mis pelis", true)).thenReturn(r);

		assertEquals(r, controller.crear(peticion(), auth));
	}

	@Test
	void misListasDevuelveLasDelUsuario() {
		List<ListaResponse> lista = List.of(mock(ListaResponse.class));
		when(servicio.misListas("a@a.com")).thenReturn(lista);

		assertEquals(lista, controller.misListas(auth));
	}

	@Test
	void listasParaObraDevuelveCualesContienenLaObra() {
		List<ListaConObraResponse> lista = List.of();
		when(servicio.listasParaObra("a@a.com", 5L)).thenReturn(lista);

		assertEquals(lista, controller.listasParaObra(5L, auth));
	}

	@Test
	void obtenerListaDevuelveElDetalle() {
		ListaDetalleResponse r = mock(ListaDetalleResponse.class);
		when(servicio.obtenerLista("a@a.com", 10L)).thenReturn(r);

		assertEquals(r, controller.obtenerLista(10L, auth));
	}

	@Test
	void modificarPasaLosDatosAlServicio() {
		ListaResponse r = mock(ListaResponse.class);
		when(servicio.modificar("a@a.com", 10L, "Favoritas", "Mis pelis", true)).thenReturn(r);

		assertEquals(r, controller.modificar(10L, peticion(), auth));
	}

	@Test
	void eliminarLlamaAlServicio() {
		controller.eliminar(10L, auth);

		verify(servicio).eliminar("a@a.com", 10L);
	}

	@Test
	void anadirYQuitarObraLlamanAlServicio() {
		ListaResponse r = mock(ListaResponse.class);
		when(servicio.anadirObra("a@a.com", 10L, 5L)).thenReturn(r);
		when(servicio.quitarObra("a@a.com", 10L, 5L)).thenReturn(r);

		assertEquals(r, controller.anadirObra(10L, 5L, auth));
		assertEquals(r, controller.quitarObra(10L, 5L, auth));
	}

	@Test
	void listasPublicasBuscarYSugerenciasUsanElServicio() {
		List<ListaResponse> lista = List.of();
		when(servicio.obtenerListasPublicas()).thenReturn(lista);
		when(servicio.buscarListas("ab")).thenReturn(lista);
		when(servicio.obtenerSugerenciasListas("ab")).thenReturn(lista);

		assertEquals(lista, controller.listasPublicas());
		assertEquals(lista, controller.buscarListas("ab"));
		assertEquals(lista, controller.sugerencias("ab"));
	}

	@Test
	void unErrorDeNegocioSeConvierteEnSuMensaje() {
		assertEquals("Lista no encontrada", controller.manejarError(new IllegalArgumentException("Lista no encontrada")));
	}
}
