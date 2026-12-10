package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import com.example.demo.dto.FavoritoResponse;
import com.example.demo.entity.TipoObra;
import com.example.demo.service.FavoritoService;

/**
 * Pruebas de FavoritoController (H4.1).
 * Caja negra: cada operación (ver, añadir, quitar, sustituir, reordenar) llega al servicio
 * con el usuario de la sesión. Caja blanca: el manejador de errores de negocio.
 */
class FavoritoControllerTest {

	private FavoritoService servicio;
	private Authentication auth;
	private FavoritoController controller;

	@BeforeEach
	void preparar() {
		servicio = mock(FavoritoService.class);
		auth = mock(Authentication.class);
		when(auth.getName()).thenReturn("a@a.com");
		controller = new FavoritoController(servicio);
	}

	@Test
	void misFavoritosDevuelveLoQueDiceElServicio() {
		List<FavoritoResponse> lista = List.of(mock(FavoritoResponse.class));
		when(servicio.misFavoritos("a@a.com")).thenReturn(lista);

		assertEquals(lista, controller.misFavoritos(auth));
	}

	@Test
	void anadirLlamaAlServicioConLaObra() {
		FavoritoResponse r = mock(FavoritoResponse.class);
		when(servicio.anadir("a@a.com", 5L)).thenReturn(r);

		assertEquals(r, controller.anadir(5L, auth));
	}

	@Test
	void quitarLlamaAlServicioConLaObra() {
		controller.quitar(5L, auth);

		verify(servicio).quitar("a@a.com", 5L);
	}

	@Test
	void sustituirLlamaAlServicioConLasDosObras() {
		FavoritoResponse r = mock(FavoritoResponse.class);
		when(servicio.sustituir("a@a.com", 5L, 6L)).thenReturn(r);

		assertEquals(r, controller.sustituir(5L, 6L, auth));
	}

	@Test
	void reordenarLlamaAlServicioConElTipoYElOrden() {
		List<FavoritoResponse> lista = List.of();
		when(servicio.reordenar("a@a.com", TipoObra.LIBRO, List.of(2L, 1L))).thenReturn(lista);

		assertEquals(lista, controller.reordenar(TipoObra.LIBRO, List.of(2L, 1L), auth));
	}

	@Test
	void unErrorDeNegocioSeConvierteEnSuMensaje() {
		assertEquals("Ya está", controller.manejarError(new IllegalArgumentException("Ya está")));
	}
}
