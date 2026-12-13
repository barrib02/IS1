package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.entity.Resena;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Valoracion;
import com.example.demo.service.PerfilService;
import com.example.demo.service.ResenaService;
import com.example.demo.service.ValoracionService;

// H1.12 y H1.13: solo el autor puede crear, editar o eliminar sus valoraciones y reseñas.
class ValoracionResenaPropiedadTest {

	private ValoracionService valoracionService;
	private ResenaService resenaService;
	private PerfilService perfilService;
	private ValoracionController valoraciones;
	private ResenaController resenas;
	private Authentication auth;

	@BeforeEach
	void preparar() {
		valoracionService = mock(ValoracionService.class);
		resenaService = mock(ResenaService.class);
		perfilService = mock(PerfilService.class);
		valoraciones = new ValoracionController(valoracionService, perfilService);
		resenas = new ResenaController(resenaService, perfilService, valoracionService);

		Usuario yo = mock(Usuario.class);
		when(yo.getId()).thenReturn(1L);
		when(perfilService.obtenerUsuarioPorEmail("yo@test.com")).thenReturn(yo);
		auth = mock(Authentication.class);
		when(auth.getName()).thenReturn("yo@test.com");
	}

	private static void assertEstado(HttpStatus esperado, Runnable accion) {
		ResponseStatusException e = assertThrows(ResponseStatusException.class, accion::run);
		assertEquals(esperado, HttpStatus.valueOf(e.getStatusCode().value()));
	}

	// ---------- Valoraciones ----------

	@Test
	void crearValoracionIgnoraElUsuarioDelCuerpoYUsaElDeLaSesion() {
		Valoracion v = new Valoracion(null, 5L, 4, 99L);
		when(valoracionService.crearValoracion(any(Valoracion.class))).thenAnswer(i -> i.getArgument(0));

		Valoracion resultado = valoraciones.crearValoracion(v, auth);

		assertEquals(1L, resultado.getUsuarioId());
	}

	@Test
	void crearValoracionSinSesionDa401() {
		assertEstado(HttpStatus.UNAUTHORIZED, () -> valoraciones.crearValoracion(new Valoracion(), null));
	}

	@Test
	void editarValoracionPropiaFunciona() {
		Valoracion propia = new Valoracion(7L, 5L, 3, 1L);
		when(valoracionService.obtenerValoracion(7L)).thenReturn(propia);
		Valoracion cambio = new Valoracion(null, null, 5, null);

		valoraciones.editarValoracion(7L, cambio, auth);

		verify(valoracionService).editarValoracion(7L, 5);
	}

	@Test
	void editarValoracionAjenaDa403() {
		Valoracion ajena = new Valoracion(7L, 5L, 3, 2L);
		when(valoracionService.obtenerValoracion(7L)).thenReturn(ajena);

		assertEstado(HttpStatus.FORBIDDEN,
				() -> valoraciones.editarValoracion(7L, new Valoracion(null, null, 5, null), auth));
		verify(valoracionService, never()).editarValoracion(anyLong(), any());
	}

	@Test
	void eliminarValoracionPropiaFunciona() {
		Valoracion propia = new Valoracion(7L, 5L, 3, 1L);
		when(valoracionService.obtenerValoracion(7L)).thenReturn(propia);

		assertEquals(HttpStatus.NO_CONTENT, valoraciones.eliminarValoracion(7L, auth).getStatusCode());
		verify(valoracionService).eliminarValoracion(7L);
	}

	@Test
	void eliminarValoracionAjenaDa403() {
		Valoracion ajena = new Valoracion(7L, 5L, 3, 2L);
		when(valoracionService.obtenerValoracion(7L)).thenReturn(ajena);

		assertEstado(HttpStatus.FORBIDDEN, () -> valoraciones.eliminarValoracion(7L, auth));
		verify(valoracionService, never()).eliminarValoracion(anyLong());
	}

	// ---------- Reseñas ----------

	@Test
	void crearResenaUsaElUsuarioDeLaSesion() {
		Resena r = new Resena(null, 5L, "Muy buena", 99L);
		when(resenaService.crearResena(any(Resena.class))).thenAnswer(i -> i.getArgument(0));

		Resena resultado = resenas.crearResena(r, auth);

		assertEquals(1L, resultado.getUsuarioId());
	}

	@Test
	void crearResenaSobreValoracionAjenaDa403() {
		Valoracion ajena = new Valoracion(7L, 5L, 3, 2L);
		when(valoracionService.obtenerValoracion(7L)).thenReturn(ajena);
		Resena r = new Resena(null, 5L, "Texto", null);
		r.setValoracionId(7L);

		assertEstado(HttpStatus.FORBIDDEN, () -> resenas.crearResena(r, auth));
		verify(resenaService, never()).crearResena(any());
	}

	@Test
	void crearResenaSobreValoracionPropiaFunciona() {
		Valoracion propia = new Valoracion(7L, 5L, 3, 1L);
		when(valoracionService.obtenerValoracion(7L)).thenReturn(propia);
		Resena r = new Resena(null, 5L, "Texto", null);
		r.setValoracionId(7L);

		resenas.crearResena(r, auth);

		verify(resenaService).crearResena(r);
	}

	@Test
	void crearResenaSinSesionDa401() {
		assertEstado(HttpStatus.UNAUTHORIZED, () -> resenas.crearResena(new Resena(), null));
	}

	@Test
	void editarResenaPropiaFunciona() {
		Resena propia = new Resena(3L, 5L, "Antes", 1L);
		when(resenaService.obtenerResena(3L)).thenReturn(propia);

		resenas.editarResena(3L, new Resena(null, null, "Ahora", null), auth);

		verify(resenaService).editarResena(3L, "Ahora");
	}

	@Test
	void editarResenaAjenaDa403() {
		Resena ajena = new Resena(3L, 5L, "Antes", 2L);
		when(resenaService.obtenerResena(3L)).thenReturn(ajena);

		assertEstado(HttpStatus.FORBIDDEN,
				() -> resenas.editarResena(3L, new Resena(null, null, "Ahora", null), auth));
		verify(resenaService, never()).editarResena(anyLong(), anyString());
	}

	@Test
	void eliminarResenaPropiaFunciona() {
		Resena propia = new Resena(3L, 5L, "Antes", 1L);
		when(resenaService.obtenerResena(3L)).thenReturn(propia);

		resenas.eliminarResena(3L, auth);

		verify(resenaService).eliminarResena(3L);
	}

	@Test
	void eliminarResenaAjenaDa403() {
		Resena ajena = new Resena(3L, 5L, "Antes", 2L);
		when(resenaService.obtenerResena(3L)).thenReturn(ajena);

		assertEstado(HttpStatus.FORBIDDEN, () -> resenas.eliminarResena(3L, auth));
		verify(resenaService, never()).eliminarResena(anyLong());
	}
}
