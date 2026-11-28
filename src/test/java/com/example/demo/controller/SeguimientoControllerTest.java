package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.UsuarioResumenDTO;
import com.example.demo.service.SeguimientoService;
import com.example.demo.service.SocialService;

class SeguimientoControllerTest {

	private SeguimientoService seguimientoService;
	private SocialService socialService;
	private SeguimientoController controller;
	private Authentication auth;

	@BeforeEach
	void preparar() {
		seguimientoService = mock(SeguimientoService.class);
		socialService = mock(SocialService.class);
		controller = new SeguimientoController(seguimientoService, socialService);

		// El usuario de la sesión es alba@test.com, con id 1.
		auth = mock(Authentication.class);
		when(auth.getName()).thenReturn("alba@test.com");
		when(socialService.idDe("alba@test.com")).thenReturn(1L);
	}

	// =====================================================
	// SEGUIR / DEJAR DE SEGUIR
	// =====================================================

	@Test
	void seguirUsaElUsuarioDeLaSesionYPasaPorSocialService() {

		ResponseEntity<Void> respuesta = controller.seguir(1L, 2L, auth);

		assertEquals(HttpStatus.OK, respuesta.getStatusCode());
		verify(socialService).seguir("alba@test.com", 2L);

		// Ya no se usa el servicio antiguo, que no respeta la privacidad.
		verifyNoInteractions(seguimientoService);
	}

	@Test
	void noPermiteSeguirEnNombreDeOtroUsuario() {

		// En la URL dice que el seguidor es el usuario 5, pero la sesión es la del 1.
		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> controller.seguir(5L, 2L, auth));

		assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
		verify(socialService, never()).seguir(anyString(), anyLong());
	}

	@Test
	void dejarDeSeguirUsaElUsuarioDeLaSesion() {

		ResponseEntity<Void> respuesta = controller.dejarDeSeguir(1L, 2L, auth);

		assertEquals(HttpStatus.OK, respuesta.getStatusCode());
		verify(socialService).dejarDeSeguir("alba@test.com", 2L);
		verifyNoInteractions(seguimientoService);
	}

	@Test
	void noPermiteHacerQueOtroDejeDeSeguir() {

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> controller.dejarDeSeguir(5L, 2L, auth));

		assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
		verify(socialService, never()).dejarDeSeguir(anyString(), anyLong());
	}

	@Test
	void seguirUnaCuentaNoPublicaPropagaElForbidden() {

		when(socialService.seguir("alba@test.com", 2L))
				.thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "Este perfil es privado"));

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> controller.seguir(1L, 2L, auth));

		assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
	}

	// =====================================================
	// SEGUIDORES Y SEGUIDOS
	// =====================================================

	@Test
	void seguidoresCompruebaElAccesoYDevuelveLaLista() {

		List<UsuarioResumenDTO> lista = List.of(new UsuarioResumenDTO(1L, "alba"));

		when(seguimientoService.obtenerSeguidores(2L)).thenReturn(lista);

		List<UsuarioResumenDTO> resultado = controller.seguidores(2L, auth);

		assertEquals(lista, resultado);
		verify(socialService).comprobarAcceso("alba@test.com", 2L);
	}

	@Test
	void seguidosCompruebaElAccesoYDevuelveLaLista() {

		List<UsuarioResumenDTO> lista = List.of(new UsuarioResumenDTO(3L, "carlos"));

		when(seguimientoService.obtenerSeguidos(2L)).thenReturn(lista);

		List<UsuarioResumenDTO> resultado = controller.seguidos(2L, auth);

		assertEquals(lista, resultado);
		verify(socialService).comprobarAcceso("alba@test.com", 2L);
	}

	@Test
	void seguidoresSinAccesoNoConsultaLaLista() {

		doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN)).when(socialService).comprobarAcceso("alba@test.com",
				2L);

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> controller.seguidores(2L, auth));

		assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
		verify(seguimientoService, never()).obtenerSeguidores(anyLong());
	}

	@Test
	void seguidosSinAccesoNoConsultaLaLista() {

		doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN)).when(socialService).comprobarAcceso("alba@test.com",
				2L);

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> controller.seguidos(2L, auth));

		assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
		verify(seguimientoService, never()).obtenerSeguidos(anyLong());
	}

	@Test
	void erroresDeNegocioSeDevuelvenComoTexto() {

		String mensaje = controller.manejarError(new IllegalArgumentException("Usuario no encontrado"));

		assertEquals("Usuario no encontrado", mensaje);
	}
}
