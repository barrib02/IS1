package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import com.example.demo.entity.GeneroObra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;
import com.example.demo.service.ObraExternaService;
import com.example.demo.service.SimilaresExternasService;

class ObraExternaControllerTest {

	private ObraExternaService obraExternaService;
	private SimilaresExternasService similaresExternasService;
	private ObraExternaController controlador;
	private Authentication usuario;

	@BeforeEach
	void preparar() {

		obraExternaService = mock(ObraExternaService.class);
		similaresExternasService = mock(SimilaresExternasService.class);

		controlador = new ObraExternaController(obraExternaService, similaresExternasService);

		usuario = new UsernamePasswordAuthenticationToken("usuario", null, Collections.emptyList());
	}

	@Test
	void creaReferenciaDePeliculaTmdb() {

		Obra obra = new Obra();
		obra.setId(62L);

		when(obraExternaService.obtenerOCrearReferencia("TMDB", "671", TipoObra.PELICULA, "Harry Potter", null))
				.thenReturn(obra);

		var peticion = new ObraExternaController.ReferenciaExternaRequest("TMDB", "671", TipoObra.PELICULA,
				"Harry Potter", null);

		var respuesta = controlador.obtenerOCrearReferencia(peticion, usuario);

		assertEquals(62L, respuesta.id());

		verify(obraExternaService).obtenerOCrearReferencia("TMDB", "671", TipoObra.PELICULA, "Harry Potter", null);
	}

	@Test
	void permiteCrearReferenciaDeSerieTmdb() {

		Obra obra = new Obra();
		obra.setId(80L);

		when(obraExternaService.obtenerOCrearReferencia("TMDB", "1399", TipoObra.SERIE, "Juego de tronos", null))
				.thenReturn(obra);

		var peticion = new ObraExternaController.ReferenciaExternaRequest("TMDB", "1399", TipoObra.SERIE,
				"Juego de tronos", null);

		var respuesta = controlador.obtenerOCrearReferencia(peticion, usuario);

		assertEquals(80L, respuesta.id());
	}

	@Test
	void rechazaUsuariosSinAutenticacion() {

		var peticion = new ObraExternaController.ReferenciaExternaRequest("TMDB", "671", TipoObra.PELICULA,
				"Harry Potter", null);

		assertThrows(SecurityException.class, () -> controlador.obtenerOCrearReferencia(peticion, null));

		verifyNoInteractions(obraExternaService);
	}

	@Test
	void rechazaUsuariosAnonimos() {

		Authentication anonimo = new UsernamePasswordAuthenticationToken("anonymousUser", null,
				Collections.emptyList());

		var peticion = new ObraExternaController.ReferenciaExternaRequest("TMDB", "671", TipoObra.PELICULA,
				"Harry Potter", null);

		assertThrows(SecurityException.class, () -> controlador.obtenerOCrearReferencia(peticion, anonimo));

		verifyNoInteractions(obraExternaService);
	}

	@Test
	void buscarReferenciaExistenteDevuelveId() {

		Obra obra = new Obra();
		obra.setId(25L);

		when(obraExternaService.buscarReferencia("TMDB", "597", TipoObra.PELICULA)).thenReturn(Optional.of(obra));

		var respuesta = controlador.buscarReferencia("TMDB", "597", TipoObra.PELICULA);

		assertEquals(25L, respuesta.id());

		verify(obraExternaService).buscarReferencia("TMDB", "597", TipoObra.PELICULA);
	}

	@Test
	void buscarReferenciaInexistenteDevuelve404() {

		when(obraExternaService.buscarReferencia("TMDB", "597", TipoObra.PELICULA)).thenReturn(Optional.empty());

		ResponseStatusException excepcion = assertThrows(ResponseStatusException.class,
				() -> controlador.buscarReferencia("TMDB", "597", TipoObra.PELICULA));

		assertEquals(HttpStatus.NOT_FOUND, excepcion.getStatusCode());

		verify(obraExternaService, never()).obtenerOCrearReferencia(any(), any(), any(), any(), any());
	}

	// Nuevas pruebas del Sprint 5.

	@Test
	void debeEnviarIdiomaDeLibroAlServicio() {

		Obra obra = new Obra();
		obra.setId(101L);

		when(obraExternaService.obtenerOCrearReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro de prueba", "es"))
				.thenReturn(obra);

		var peticion = new ObraExternaController.ReferenciaExternaRequest("GOOGLE_BOOKS", "123", TipoObra.LIBRO,
				"Libro de prueba", "es");

		var respuesta = controlador.obtenerOCrearReferencia(peticion, usuario);

		assertEquals(101L, respuesta.id());

		verify(obraExternaService).obtenerOCrearReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro de prueba",
				"es");
	}

	@Test
	void debeEnviarIdiomaDePeliculaAlServicio() {

		Obra obra = new Obra();
		obra.setId(102L);

		when(obraExternaService.obtenerOCrearReferencia("TMDB", "671", TipoObra.PELICULA, "Harry Potter", "en"))
				.thenReturn(obra);

		var peticion = new ObraExternaController.ReferenciaExternaRequest("TMDB", "671", TipoObra.PELICULA,
				"Harry Potter", "en");

		var respuesta = controlador.obtenerOCrearReferencia(peticion, usuario);

		assertEquals(102L, respuesta.id());

		verify(obraExternaService).obtenerOCrearReferencia("TMDB", "671", TipoObra.PELICULA, "Harry Potter", "en");
	}

	@Test
	void debeEnviarIdiomaDeSerieAlServicio() {

		Obra obra = new Obra();
		obra.setId(103L);

		when(obraExternaService.obtenerOCrearReferencia("TMDB", "1", TipoObra.SERIE, "La casa de papel", "es"))
				.thenReturn(obra);

		var peticion = new ObraExternaController.ReferenciaExternaRequest("TMDB", "1", TipoObra.SERIE,
				"La casa de papel", "es");

		var respuesta = controlador.obtenerOCrearReferencia(peticion, usuario);

		assertEquals(103L, respuesta.id());

		verify(obraExternaService).obtenerOCrearReferencia("TMDB", "1", TipoObra.SERIE, "La casa de papel", "es");
	}

	@Test
	void debePermitirVideojuegoSinIdioma() {

		Obra obra = new Obra();
		obra.setId(104L);

		when(obraExternaService.obtenerOCrearReferencia("RAWG", "123", TipoObra.VIDEOJUEGO, "Videojuego de prueba",
				null)).thenReturn(obra);

		var peticion = new ObraExternaController.ReferenciaExternaRequest("RAWG", "123", TipoObra.VIDEOJUEGO,
				"Videojuego de prueba", null);

		var respuesta = controlador.obtenerOCrearReferencia(peticion, usuario);

		assertEquals(104L, respuesta.id());

		verify(obraExternaService).obtenerOCrearReferencia("RAWG", "123", TipoObra.VIDEOJUEGO, "Videojuego de prueba",
				null);
	}

	@Test
	void debeRechazarUsuarioNoAutenticadoAunqueEnvieIdioma() {

		var peticion = new ObraExternaController.ReferenciaExternaRequest("GOOGLE_BOOKS", "123", TipoObra.LIBRO,
				"Libro de prueba", "es");

		assertThrows(SecurityException.class, () -> controlador.obtenerOCrearReferencia(peticion, null));

		verifyNoInteractions(obraExternaService);
	}

	@Test
	void debeConvertirYEnviarGenerosConocidos() {

		Obra obra = new Obra();
		obra.setId(200L);

		Set<GeneroObra> generos = Set.of(GeneroObra.FANTASIA, GeneroObra.AVENTURA);

		when(obraExternaService.obtenerOCrearReferencia("TMDB", "671", TipoObra.PELICULA, "Harry Potter", "en",
				generos)).thenReturn(obra);

		var peticion = new ObraExternaController.ReferenciaExternaRequest("TMDB", "671", TipoObra.PELICULA,
				"Harry Potter", "en", List.of("Fantasy", "Adventure"));

		var respuesta = controlador.obtenerOCrearReferencia(peticion, usuario);

		assertEquals(200L, respuesta.id());

		verify(obraExternaService).obtenerOCrearReferencia("TMDB", "671", TipoObra.PELICULA, "Harry Potter", "en",
				generos);
	}

	@Test
	void debeConvertirYEnviarGenerosDinamicos() {

		Obra obra = new Obra();
		obra.setId(201L);

		when(obraExternaService.obtenerOCrearReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro", "es", Set.of(),
				Set.of("FICCION", "CLASICOS"))).thenReturn(obra);

		var peticion = new ObraExternaController.ReferenciaExternaRequest("GOOGLE_BOOKS", "123", TipoObra.LIBRO,
				"Libro", "es", List.of("Fiction / Classics"));

		var respuesta = controlador.obtenerOCrearReferencia(peticion, usuario);

		assertEquals(201L, respuesta.id());

		verify(obraExternaService).obtenerOCrearReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro", "es",
				Set.of(), Set.of("FICCION", "CLASICOS"));
	}

	@Test
	void debeEnviarGenerosConocidosYDinamicosSinDuplicados() {

		Obra obra = new Obra();
		obra.setId(202L);

		Set<GeneroObra> generos = Set.of(GeneroObra.FANTASIA);

		Set<String> externos = Set.of("FICCION", "CYBERPUNK");

		when(obraExternaService.obtenerOCrearReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro", "en", generos,
				externos)).thenReturn(obra);

		var peticion = new ObraExternaController.ReferenciaExternaRequest("GOOGLE_BOOKS", "123", TipoObra.LIBRO,
				"Libro", "en", List.of("Fiction / Fantasy", "Fantasía", "Cyberpunk", "CYBERPUNK"));

		var respuesta = controlador.obtenerOCrearReferencia(peticion, usuario);

		assertEquals(202L, respuesta.id());

		verify(obraExternaService).obtenerOCrearReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro", "en",
				generos, externos);
	}

	@Test
	void debePermitirReferenciaSinGenerosValidos() {

		Obra obra = new Obra();
		obra.setId(203L);

		when(obraExternaService.obtenerOCrearReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro", "es"))
				.thenReturn(obra);

		var peticion = new ObraExternaController.ReferenciaExternaRequest("GOOGLE_BOOKS", "123", TipoObra.LIBRO,
				"Libro", "es", List.of("General", "", "Unknown"));

		var respuesta = controlador.obtenerOCrearReferencia(peticion, usuario);

		assertEquals(203L, respuesta.id());

		verify(obraExternaService).obtenerOCrearReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro", "es");
	}

	@Test
	void debeRechazarUsuarioNoAutenticadoAunqueEnvieGeneros() {

		var peticion = new ObraExternaController.ReferenciaExternaRequest("GOOGLE_BOOKS", "123", TipoObra.LIBRO,
				"Libro", "es", List.of("Fiction", "Fantasy"));

		assertThrows(SecurityException.class, () -> controlador.obtenerOCrearReferencia(peticion, null));

		verifyNoInteractions(obraExternaService);
	}
}