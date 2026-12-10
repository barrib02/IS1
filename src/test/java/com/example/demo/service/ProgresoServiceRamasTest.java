package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.ProgresoRequest;
import com.example.demo.dto.ProgresoResponse;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoUsuarioObra;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.EstadoUsuarioObraRepository;
import com.example.demo.repository.ObraRepository;

/**
 * Pruebas complementarias de ProgresoService (H2.x: progreso de libros y series).
 *
 * Caja negra: valores límite de páginas, temporada y capítulo; consulta del progreso y
 * listado de obras en curso.
 * Caja blanca: registro existente sin cambios (no genera actividad), obra abandonada que
 * vuelve a "en curso", series de la comunidad (sin TMDB), temporada inexistente (404),
 * respuesta de TMDB mal formada, y filtrado de obras desaparecidas.
 */
class ProgresoServiceRamasTest {

	private EstadoUsuarioObraRepository repo;
	private ObraRepository obraRepo;
	private ActividadService actividad;
	private TmdbService tmdb;
	private ProgresoService servicio;

	@BeforeEach
	void preparar() {
		repo = mock(EstadoUsuarioObraRepository.class);
		obraRepo = mock(ObraRepository.class);
		PerfilService perfil = mock(PerfilService.class);
		actividad = mock(ActividadService.class);
		tmdb = mock(TmdbService.class);
		servicio = new ProgresoService(repo, obraRepo, perfil, actividad, tmdb);

		Usuario u = new Usuario();
		ReflectionTestUtils.setField(u, "id", 1L);
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(u);
		when(repo.save(any(EstadoUsuarioObra.class))).thenAnswer(i -> i.getArgument(0));
	}

	private Obra obra(Long id, TipoObra tipo, String fuente) {
		Obra o = new Obra();
		o.setId(id);
		o.setTitulo("Obra " + id);
		o.setTipo(tipo);
		o.setFuenteApi(fuente);
		o.setIdExterno("77");
		when(obraRepo.findById(id)).thenReturn(Optional.of(o));
		return o;
	}

	private ProgresoRequest libro(Integer paginas) {
		ProgresoRequest r = new ProgresoRequest();
		r.setPaginasLeidas(paginas);
		return r;
	}

	private ProgresoRequest serie(Integer temporada, Integer capitulo) {
		ProgresoRequest r = new ProgresoRequest();
		r.setTemporadaActual(temporada);
		r.setCapituloActual(capitulo);
		return r;
	}

	// ---------- Validación de valores ----------

	@Test
	void laObraInexistenteLanzaExcepcion() {
		when(obraRepo.findById(5L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> servicio.guardar("a@a.com", 5L, libro(1)));
	}

	@Test
	void laCantidadDePaginasEsObligatoria() {
		obra(10L, TipoObra.LIBRO, null);

		assertThrows(IllegalArgumentException.class, () -> servicio.guardar("a@a.com", 10L, libro(null)));
	}

	@Test
	void sePermiteCeroPaginasPeroNoMasDeCienMil() {
		obra(10L, TipoObra.LIBRO, null);

		assertEquals(0, servicio.guardar("a@a.com", 10L, libro(0)).getPaginasLeidas());
		assertEquals(100000, servicio.guardar("a@a.com", 10L, libro(100000)).getPaginasLeidas());
		assertThrows(IllegalArgumentException.class, () -> servicio.guardar("a@a.com", 10L, libro(100001)));
	}

	@Test
	void laTemporadaYElCapituloDebenSerAlMenosUno() {
		obra(10L, TipoObra.SERIE, null);

		assertThrows(IllegalArgumentException.class, () -> servicio.guardar("a@a.com", 10L, serie(0, 1)));
		assertThrows(IllegalArgumentException.class, () -> servicio.guardar("a@a.com", 10L, serie(1, 0)));
		assertThrows(IllegalArgumentException.class, () -> servicio.guardar("a@a.com", 10L, serie(null, 1)));
		assertThrows(IllegalArgumentException.class, () -> servicio.guardar("a@a.com", 10L, serie(1, null)));
	}

	// ---------- Actividad y estado ----------

	@Test
	void siElProgresoNoCambiaNoSeRegistraActividad() {
		obra(10L, TipoObra.LIBRO, null);
		EstadoUsuarioObra existente = new EstadoUsuarioObra(1L, 10L, EstadoObra.EN_CURSO);
		existente.setPaginasLeidas(50);
		when(repo.findByUsuarioIdAndObraId(1L, 10L)).thenReturn(Optional.of(existente));

		servicio.guardar("a@a.com", 10L, libro(50));

		verify(actividad, never()).registrarActividad(any(), any(), anyString(), anyString());
	}

	@Test
	void siElProgresoCambiaSeRegistraLaActividad() {
		obra(10L, TipoObra.LIBRO, null);
		when(repo.findByUsuarioIdAndObraId(1L, 10L)).thenReturn(Optional.empty());

		servicio.guardar("a@a.com", 10L, libro(30));

		verify(actividad).registrarActividad(eq(1L), eq(10L), eq("PROGRESO"), anyString());
	}

	@Test
	void unaObraAbandonadaVuelveAEnCursoAlRegistrarProgreso() {
		obra(10L, TipoObra.LIBRO, null);
		EstadoUsuarioObra existente = new EstadoUsuarioObra(1L, 10L, EstadoObra.ABANDONADA);
		existente.setFechaCompletada(LocalDateTime.now());
		when(repo.findByUsuarioIdAndObraId(1L, 10L)).thenReturn(Optional.of(existente));

		ProgresoResponse r = servicio.guardar("a@a.com", 10L, libro(10));

		assertEquals("EN_CURSO", r.getEstado());
		assertNull(r.getFechaCompletada());
	}

	@Test
	void unaObraCompletadaMantieneSuEstadoAlActualizarElProgreso() {
		obra(10L, TipoObra.LIBRO, null);
		EstadoUsuarioObra existente = new EstadoUsuarioObra(1L, 10L, EstadoObra.COMPLETADA);
		existente.setFechaCompletada(LocalDateTime.of(2026, 1, 2, 3, 4));
		when(repo.findByUsuarioIdAndObraId(1L, 10L)).thenReturn(Optional.of(existente));

		ProgresoResponse r = servicio.guardar("a@a.com", 10L, libro(300));

		assertEquals("COMPLETADA", r.getEstado());
		assertEquals("2026-01-02", r.getFechaCompletada());
	}

	// ---------- Series y TMDB ----------

	@Test
	void unaSerieDeLaComunidadNoConsultaTmdb() {
		obra(10L, TipoObra.SERIE, null);

		servicio.guardar("a@a.com", 10L, serie(3, 7));

		verify(tmdb, never()).obtenerTemporada(anyString(), org.mockito.ArgumentMatchers.anyInt());
	}

	@Test
	void unaTemporadaInexistenteEnTmdbSeRechazaComoDatoInvalido() {
		obra(10L, TipoObra.SERIE, "TMDB");
		when(tmdb.obtenerTemporada("77", 9)).thenThrow(
				HttpClientErrorException.create(HttpStatus.NOT_FOUND, "no", HttpHeaders.EMPTY, new byte[0], null));

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> servicio.guardar("a@a.com", 10L, serie(9, 1)));
		assertEquals("La temporada seleccionada no existe", e.getMessage());
	}

	@Test
	void unaRespuestaDeTmdbMalFormadaDevuelve503() {
		obra(10L, TipoObra.SERIE, "TMDB");
		when(tmdb.obtenerTemporada("77", 1)).thenReturn("{\"season_number\":5,\"episodes\":[]}");

		ResponseStatusException e = assertThrows(ResponseStatusException.class,
				() -> servicio.guardar("a@a.com", 10L, serie(1, 1)));
		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, e.getStatusCode());
	}

	@Test
	void unaRespuestaSinListaDeEpisodiosDevuelve503() {
		obra(10L, TipoObra.SERIE, "TMDB");
		when(tmdb.obtenerTemporada("77", 1)).thenReturn("{\"season_number\":1}");

		assertThrows(ResponseStatusException.class, () -> servicio.guardar("a@a.com", 10L, serie(1, 1)));
	}

	// ---------- Consulta ----------

	@Test
	void obtenerSinRegistroDevuelveCamposNulos() {
		obra(10L, TipoObra.LIBRO, null);
		when(repo.findByUsuarioIdAndObraId(1L, 10L)).thenReturn(Optional.empty());

		ProgresoResponse r = servicio.obtener("a@a.com", 10L);

		assertEquals(10L, r.getObraId());
		assertEquals("LIBRO", r.getTipo());
		assertNull(r.getEstado());
		assertNull(r.getPaginasLeidas());
	}

	@Test
	void obtenerConRegistroDevuelveSuProgreso() {
		obra(10L, TipoObra.SERIE, null);
		EstadoUsuarioObra e = new EstadoUsuarioObra(1L, 10L, EstadoObra.EN_CURSO);
		e.setTemporadaActual(2);
		e.setCapituloActual(4);
		when(repo.findByUsuarioIdAndObraId(1L, 10L)).thenReturn(Optional.of(e));

		ProgresoResponse r = servicio.obtener("a@a.com", 10L);

		assertEquals(2, r.getTemporadaActual());
		assertEquals(4, r.getCapituloActual());
	}

	@Test
	void obtenerDeUnaObraInexistenteLanzaExcepcion() {
		when(obraRepo.findById(5L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> servicio.obtener("a@a.com", 5L));
	}

	@Test
	void enCursoSoloIncluyeObrasConProgresoYQueTodaviaExisten() {
		EstadoUsuarioObra conPaginas = new EstadoUsuarioObra(1L, 10L, EstadoObra.EN_CURSO);
		conPaginas.setPaginasLeidas(5);
		EstadoUsuarioObra sinProgreso = new EstadoUsuarioObra(1L, 11L, EstadoObra.EN_CURSO);
		EstadoUsuarioObra conSerie = new EstadoUsuarioObra(1L, 12L, EstadoObra.EN_CURSO);
		conSerie.setTemporadaActual(1);
		EstadoUsuarioObra obraBorrada = new EstadoUsuarioObra(1L, 13L, EstadoObra.EN_CURSO);
		obraBorrada.setPaginasLeidas(1);
		when(repo.findByUsuarioIdAndEstadoOrderByFechaActualizacionDesc(1L, EstadoObra.EN_CURSO))
				.thenReturn(List.of(conPaginas, sinProgreso, conSerie, obraBorrada));
		Obra o10 = new Obra();
		o10.setId(10L);
		o10.setTitulo("A");
		Obra o12 = new Obra();
		o12.setId(12L);
		o12.setTitulo("B");
		when(obraRepo.findAllById(any())).thenReturn(List.of(o10, o12));

		List<ProgresoResponse> r = servicio.enCurso("a@a.com");

		assertEquals(List.of(10L, 12L), r.stream().map(ProgresoResponse::getObraId).toList());
	}
}
