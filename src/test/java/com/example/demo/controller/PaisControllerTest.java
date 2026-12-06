package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.service.PaisService;

class PaisControllerTest {

	private PaisService paisService;
	private PaisController controlador;
	private Authentication auth;

	@BeforeEach
	void preparar() {

		paisService = mock(PaisService.class);
		controlador = new PaisController(paisService);

		auth = new UsernamePasswordAuthenticationToken("a@a.com", null, List.of());
	}

	@Test
	void debeObtenerPaisDelUsuario() {

		when(paisService.obtenerPais("a@a.com")).thenReturn("ES");

		assertEquals("ES", controlador.obtenerPais(auth).get("pais"));
	}

	@Test
	void debeActualizarPaisDelUsuario() {

		when(paisService.actualizarPais("a@a.com", "MX")).thenReturn("MX");

		assertEquals("MX", controlador.actualizarPais(auth, new PaisController.PaisRequest("MX")).get("pais"));

		verify(paisService).actualizarPais("a@a.com", "MX");
	}

	@Test
	void debeRechazarPaisInvalido() {

		when(paisService.actualizarPais("a@a.com", "ZZ")).thenThrow(new IllegalArgumentException("País inválido"));

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> controlador.actualizarPais(auth, new PaisController.PaisRequest("ZZ")));

		assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
	}

	@Test
	void debeRechazarConsultaSinSesion() {

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> controlador.obtenerPais(null));

		assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());

		verifyNoInteractions(paisService);
	}

	@Test
	void debeRechazarActualizacionSinSesion() {

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> controlador.actualizarPais(null, new PaisController.PaisRequest("MX")));

		assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());

		verifyNoInteractions(paisService);
	}

	@Test
	void debeDevolverListaDePaises() {

		when(paisService.obtenerPaises()).thenReturn(List.of(Map.of("codigo", "ES", "nombre", "España")));

		assertEquals("ES", controlador.obtenerPaises(auth).get(0).get("codigo"));
	}

	@Test
	void debeRechazarUsuarioAnonimo() {

		Authentication anonimo = new UsernamePasswordAuthenticationToken("anonymousUser", null, List.of());

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> controlador.obtenerPais(anonimo));

		assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());

		verifyNoInteractions(paisService);
	}
}