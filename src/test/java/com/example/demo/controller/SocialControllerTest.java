package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import com.example.demo.dto.SocialDTOs;
import com.example.demo.dto.UsuarioBusquedaDTO;
import com.example.demo.entity.PrivacidadPerfil;
import com.example.demo.service.SocialService;
import com.example.demo.service.FavoritoService;
import com.example.demo.service.ListaService;

class SocialControllerTest {

	private SocialService service;
	private FavoritoService favoritoService;
	private ListaService listaService;
	private SocialController controller;
	private Authentication auth;

	@BeforeEach
	void preparar() {
		service = mock(SocialService.class);
		favoritoService = mock(FavoritoService.class);
		listaService = mock(ListaService.class);
		controller = new SocialController(service, favoritoService, listaService);

		auth = mock(Authentication.class);
		when(auth.getName()).thenReturn("alba@test.com");
	}

	@Test
	void vistaIdentificaAlSolicitanteDesdeLaSesion() {

		SocialDTOs.Vista vista = new SocialDTOs.Vista(2L, "Juan", "Bio", null, null, "PUBLICO", false, 3L, 4L, true,
				"NO_SIGUE");

		when(service.vista("alba@test.com", 2L)).thenReturn(vista);

		SocialDTOs.Vista resultado = controller.vista(2L, auth);

		assertEquals("Juan", resultado.nombre());
		verify(service).vista("alba@test.com", 2L);
	}

	@Test
	void seguidoresDelegaEnElServicio() {

		List<UsuarioBusquedaDTO> lista = List.of(new UsuarioBusquedaDTO(1L, "Alba", null, PrivacidadPerfil.PUBLICO));

		when(service.seguidores("alba@test.com", 2L)).thenReturn(lista);

		assertEquals(lista, controller.seguidores(2L, auth));
	}

	@Test
	void seguidosDelegaEnElServicio() {

		List<UsuarioBusquedaDTO> lista = List.of(new UsuarioBusquedaDTO(3L, "Carlos", null, PrivacidadPerfil.PUBLICO));

		when(service.seguidos("alba@test.com", 2L)).thenReturn(lista);

		assertEquals(lista, controller.seguidos(2L, auth));
	}

	@Test
	void seguirDevuelveLaRelacionResultante() {

		when(service.seguir("alba@test.com", 2L)).thenReturn("SOLICITUD_ENVIADA");

		Map<String, String> respuesta = controller.seguir(2L, auth);

		assertEquals("SOLICITUD_ENVIADA", respuesta.get("relacion"));
		verify(service).seguir("alba@test.com", 2L);
	}

	@Test
	void dejarDeSeguirDevuelveNoSigue() {

		when(service.dejarDeSeguir("alba@test.com", 2L)).thenReturn("NO_SIGUE");

		Map<String, String> respuesta = controller.dejarDeSeguir(2L, auth);

		assertEquals("NO_SIGUE", respuesta.get("relacion"));
		verify(service).dejarDeSeguir("alba@test.com", 2L);
	}

	@Test
	void solicitudesDevuelveLasRecibidas() {

		List<SocialDTOs.Solicitud> lista = List.of(new SocialDTOs.Solicitud(2L, "Juan", null, false));

		when(service.solicitudesRecibidas("alba@test.com")).thenReturn(lista);

		assertEquals(lista, controller.solicitudes(auth));
	}

	@Test
	void aceptarLlamaAlServicioYDevuelveAceptada() {

		Map<String, String> respuesta = controller.aceptar(2L, auth);

		assertEquals("ACEPTADA", respuesta.get("estado"));
		verify(service).aceptar("alba@test.com", 2L);
	}

	@Test
	void rechazarLlamaAlServicioYDevuelveRechazada() {

		Map<String, String> respuesta = controller.rechazar(2L, auth);

		assertEquals("RECHAZADA", respuesta.get("estado"));
		verify(service).rechazar("alba@test.com", 2L);
	}

	@Test
	void erroresDeNegocioSeDevuelvenComoTexto() {

		String mensaje = controller.manejarError(new IllegalArgumentException("No puedes seguirte a ti mismo"));

		assertEquals("No puedes seguirte a ti mismo", mensaje);
	}
}
