package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.SearchResultDTO;
import com.example.demo.entity.Usuario;
import com.example.demo.service.PerfilService;
import com.example.demo.service.RecomendacionService;

class RecomendacionControllerTest {

	private RecomendacionService recomendacionService;
	private PerfilService perfilService;
	private RecomendacionController controlador;

	@BeforeEach
	void preparar() {

		recomendacionService = mock(RecomendacionService.class);

		perfilService = mock(PerfilService.class);

		controlador = new RecomendacionController(recomendacionService, perfilService);
	}

	@Test
	void debeDevolverRecomendacionesDelUsuarioAutenticado() {

		Authentication auth = new UsernamePasswordAuthenticationToken("usuario@a.com", null, List.of());

		Usuario usuario = mock(Usuario.class);

		when(usuario.getId()).thenReturn(1L);

		when(perfilService.obtenerUsuarioPorEmail("usuario@a.com")).thenReturn(usuario);

		SearchResultDTO dto = new SearchResultDTO(2L, "Harry Potter", "LIBRO");

		when(recomendacionService.recomendar(1L)).thenReturn(List.of(dto));

		List<SearchResultDTO> resultado = controlador.recomendar(auth);

		assertEquals(1, resultado.size());
		assertEquals("Harry Potter", resultado.get(0).getTitulo());

		verify(recomendacionService).recomendar(1L);
	}

	@Test
	void debeRechazarUsuarioSinSesion() {

		ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> controlador.recomendar(null));

		assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());

		verifyNoInteractions(perfilService, recomendacionService);
	}

	@Test
	void debeRechazarUsuarioAnonimo() {

		Authentication auth = new UsernamePasswordAuthenticationToken("anonymousUser", null, List.of());

		ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> controlador.recomendar(auth));

		assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());

		verifyNoInteractions(perfilService, recomendacionService);
	}

	@Test
	void debeDevolverListaVaciaSiNoHayPreferencias() {

		Authentication auth = new UsernamePasswordAuthenticationToken("usuario@a.com", null, List.of());

		Usuario usuario = mock(Usuario.class);

		when(usuario.getId()).thenReturn(1L);

		when(perfilService.obtenerUsuarioPorEmail("usuario@a.com")).thenReturn(usuario);

		when(recomendacionService.recomendar(1L)).thenReturn(List.of());

		assertTrue(controlador.recomendar(auth).isEmpty());
	}
}