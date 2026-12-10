package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.demo.dto.ReporteRequest;
import com.example.demo.dto.ReporteResponse;
import com.example.demo.entity.ComentarioResena;
import com.example.demo.entity.EstadoReporte;
import com.example.demo.entity.MotivoReporte;
import com.example.demo.entity.Reporte;
import com.example.demo.entity.Resena;
import com.example.demo.entity.TipoContenido;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.ComentarioResenaRepository;
import com.example.demo.repository.ReporteRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.UsuarioRepository;

/**
 * Pruebas unitarias de ReporteService (H8.2: reportar contenido).
 *
 * Caja negra: un usuario puede reportar una reseña o un comentario de otra persona, no el
 * suyo ni dos veces; solo un moderador ve los reportes y decide eliminarlos o descartarlos.
 * Caja blanca: validación de cada campo del formulario, contenido inexistente, detalle de
 * 500 caracteres, reporte ya revisado y cierre de todos los reportes del mismo contenido.
 */
class ReporteServiceTest {

	private ReporteRepository reporteRepository;
	private PerfilService perfilService;
	private UsuarioRepository usuarioRepository;
	private ResenaRepository resenaRepository;
	private ComentarioResenaRepository comentarioRepository;
	private NotificacionService notificacionService;

	private ReporteService service;

	private Usuario yo;
	private Usuario moderador;

	@BeforeEach
	void preparar() {
		reporteRepository = mock(ReporteRepository.class);
		perfilService = mock(PerfilService.class);
		usuarioRepository = mock(UsuarioRepository.class);
		resenaRepository = mock(ResenaRepository.class);
		comentarioRepository = mock(ComentarioResenaRepository.class);
		notificacionService = mock(NotificacionService.class);

		service = new ReporteService(reporteRepository, perfilService, usuarioRepository, resenaRepository,
				comentarioRepository, notificacionService);

		yo = usuario(1L, "Alba");
		moderador = usuario(9L, "Mod");
		Usuario autor = usuario(2L, "Juan");

		when(perfilService.obtenerUsuarioPorEmail("alba@test.com")).thenReturn(yo);
		when(perfilService.obtenerUsuarioPorEmail("mod@test.com")).thenReturn(moderador);
		when(perfilService.esModerador("mod@test.com")).thenReturn(true);
		when(perfilService.esModerador("alba@test.com")).thenReturn(false);

		when(usuarioRepository.findById(1L)).thenReturn(Optional.of(yo));
		when(usuarioRepository.findById(2L)).thenReturn(Optional.of(autor));
		when(reporteRepository.save(any(Reporte.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	private Usuario usuario(Long id, String nombre) {
		Usuario u = mock(Usuario.class);
		when(u.getId()).thenReturn(id);
		when(u.getNombre()).thenReturn(nombre);
		return u;
	}

	// Una reseña de Juan (usuario 2) sobre la obra 7.
	private Resena resenaDeJuan() {
		Resena r = mock(Resena.class);
		when(r.getUsuarioId()).thenReturn(2L);
		when(r.getObraId()).thenReturn(7L);
		when(r.getTexto()).thenReturn("Texto ofensivo");
		when(resenaRepository.findById(50L)).thenReturn(Optional.of(r));
		return r;
	}

	private ReporteRequest peticion(String tipo, Long contenidoId, String motivo, String detalle) {
		return new ReporteRequest(tipo, contenidoId, motivo, detalle);
	}

	// ---------- Crear un reporte ----------

	@Test
	void reportarUnaResenaAjenaCreaUnReportePendiente() {
		resenaDeJuan();
		when(reporteRepository.existsByReportanteIdAndTipoContenidoAndContenidoId(1L, TipoContenido.RESENA, 50L))
				.thenReturn(false);

		ReporteResponse r = service.crear("alba@test.com", peticion("resena", 50L, "spam", "  Es publicidad  "));

		assertEquals("RESENA", r.tipoContenido());
		assertEquals("SPAM", r.motivo());
		assertEquals("PENDIENTE", r.estado());
		assertEquals("Es publicidad", r.detalle());
		assertEquals("Alba", r.reportadoPor());
		assertEquals("Juan", r.autorContenido());
	}

	@Test
	void reportarSinDetalleLoGuardaComoNulo() {
		resenaDeJuan();

		ReporteResponse r = service.crear("alba@test.com", peticion("RESENA", 50L, "ACOSO", "   "));

		assertEquals(null, r.detalle());
	}

	@Test
	void reportarUnComentarioTomaLaObraDeSuResena() {
		resenaDeJuan();
		ComentarioResena c = mock(ComentarioResena.class);
		when(c.getUsuarioId()).thenReturn(2L);
		when(c.getResenaId()).thenReturn(50L);
		when(c.getTexto()).thenReturn("Comentario ofensivo");
		when(comentarioRepository.findById(60L)).thenReturn(Optional.of(c));

		ReporteResponse r = service.crear("alba@test.com", peticion("COMENTARIO", 60L, "ODIO", null));

		assertEquals("COMENTARIO", r.tipoContenido());
		assertEquals(7L, r.obraId());
		assertEquals("Comentario ofensivo", r.textoContenido());
	}

	@Test
	void reportarUnTipoDeContenidoInvalidoLanzaError() {
		assertThrows(IllegalArgumentException.class,
				() -> service.crear("alba@test.com", peticion("video", 50L, "SPAM", null)));
	}

	@Test
	void reportarSinTipoLanzaError() {
		assertThrows(IllegalArgumentException.class,
				() -> service.crear("alba@test.com", peticion(null, 50L, "SPAM", null)));
	}

	@Test
	void reportarSinMotivoLanzaError() {
		assertThrows(IllegalArgumentException.class,
				() -> service.crear("alba@test.com", peticion("RESENA", 50L, "", null)));
	}

	@Test
	void reportarConUnMotivoInvalidoLanzaError() {
		assertThrows(IllegalArgumentException.class,
				() -> service.crear("alba@test.com", peticion("RESENA", 50L, "me_cae_mal", null)));
	}

	@Test
	void reportarSinIndicarElContenidoLanzaError() {
		assertThrows(IllegalArgumentException.class,
				() -> service.crear("alba@test.com", peticion("RESENA", null, "SPAM", null)));
	}

	@Test
	void reportarUnContenidoQueNoExisteLanzaNoSuchElement() {
		when(resenaRepository.findById(50L)).thenReturn(Optional.empty());

		assertThrows(NoSuchElementException.class,
				() -> service.crear("alba@test.com", peticion("RESENA", 50L, "SPAM", null)));
	}

	@Test
	void reportarUnComentarioQueNoExisteLanzaNoSuchElement() {
		when(comentarioRepository.findById(60L)).thenReturn(Optional.empty());

		assertThrows(NoSuchElementException.class,
				() -> service.crear("alba@test.com", peticion("COMENTARIO", 60L, "SPAM", null)));
	}

	@Test
	void noSePuedeReportarElPropioContenido() {
		Resena propia = mock(Resena.class);
		when(propia.getUsuarioId()).thenReturn(1L);
		when(resenaRepository.findById(50L)).thenReturn(Optional.of(propia));

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> service.crear("alba@test.com", peticion("RESENA", 50L, "SPAM", null)));

		assertEquals("No puedes reportar tu propio contenido", e.getMessage());
		verify(reporteRepository, never()).save(any());
	}

	@Test
	void noSePuedeReportarDosVecesElMismoContenido() {
		resenaDeJuan();
		when(reporteRepository.existsByReportanteIdAndTipoContenidoAndContenidoId(1L, TipoContenido.RESENA, 50L))
				.thenReturn(true);

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> service.crear("alba@test.com", peticion("RESENA", 50L, "SPAM", null)));

		assertEquals("Ya has reportado este contenido", e.getMessage());
	}

	@Test
	void unDetalleDeMasDe500CaracteresLanzaError() {
		resenaDeJuan();
		String largo = "x".repeat(501);

		assertThrows(IllegalArgumentException.class,
				() -> service.crear("alba@test.com", peticion("RESENA", 50L, "SPAM", largo)));
	}

	@Test
	void unDetalleDeExactamente500CaracteresEsValido() {
		resenaDeJuan();
		String limite = "x".repeat(500);

		ReporteResponse r = service.crear("alba@test.com", peticion("RESENA", 50L, "SPAM", limite));

		assertEquals(500, r.detalle().length());
	}

	// ---------- Listar (solo moderadores) ----------

	@Test
	void unModeradorVeLosReportesPendientes() {
		resenaDeJuan();
		Reporte rep = new Reporte(1L, TipoContenido.RESENA, 50L, MotivoReporte.SPAM, null);
		when(reporteRepository.findByEstadoOrderByFechaAsc(EstadoReporte.PENDIENTE)).thenReturn(List.of(rep));

		List<ReporteResponse> r = service.listar("mod@test.com", EstadoReporte.PENDIENTE);

		assertEquals(1, r.size());
		assertEquals("Texto ofensivo", r.get(0).textoContenido());
	}

	@Test
	void unUsuarioNormalNoPuedeListarReportes() {
		assertThrows(SecurityException.class, () -> service.listar("alba@test.com", EstadoReporte.PENDIENTE));
	}

	@Test
	void siElContenidoYaNoExisteSeMuestraComoEliminado() {
		when(resenaRepository.findById(50L)).thenReturn(Optional.empty());
		Reporte rep = new Reporte(1L, TipoContenido.RESENA, 50L, MotivoReporte.SPAM, null);
		when(reporteRepository.findByEstadoOrderByFechaAsc(EstadoReporte.PENDIENTE)).thenReturn(List.of(rep));

		ReporteResponse r = service.listar("mod@test.com", EstadoReporte.PENDIENTE).get(0);

		assertEquals("[Contenido eliminado]", r.textoContenido());
		assertEquals("—", r.autorContenido());
	}

	// ---------- Eliminar el contenido reportado ----------

	@Test
	void eliminarUnaResenaBorraSusComentariosCierraLosReportesYAvisaAlAutor() {
		resenaDeJuan();
		Reporte rep = new Reporte(1L, TipoContenido.RESENA, 50L, MotivoReporte.SPAM, null);
		Reporte otro = new Reporte(3L, TipoContenido.RESENA, 50L, MotivoReporte.ODIO, null);
		when(reporteRepository.findById(5L)).thenReturn(Optional.of(rep));
		when(reporteRepository.findByTipoContenidoAndContenidoIdAndEstado(TipoContenido.RESENA, 50L,
				EstadoReporte.PENDIENTE)).thenReturn(List.of(rep, otro));

		service.eliminarContenido("mod@test.com", 5L, "  Incumple las normas  ");

		verify(comentarioRepository).deleteByResenaId(50L);
		verify(resenaRepository).deleteById(50L);
		assertEquals(EstadoReporte.RESUELTO, rep.getEstado());
		assertEquals(EstadoReporte.RESUELTO, otro.getEstado());
		assertEquals("Incumple las normas", rep.getNotaModerador());
		assertEquals(9L, rep.getRevisadoPorId());
		verify(notificacionService).crear(any(), any(), anyString(), anyString());
	}

	@Test
	void eliminarUnComentarioNoBorraLaResena() {
		ComentarioResena c = mock(ComentarioResena.class);
		when(c.getUsuarioId()).thenReturn(2L);
		when(c.getResenaId()).thenReturn(50L);
		when(comentarioRepository.findById(60L)).thenReturn(Optional.of(c));
		when(resenaRepository.findById(50L)).thenReturn(Optional.empty());
		Reporte rep = new Reporte(1L, TipoContenido.COMENTARIO, 60L, MotivoReporte.ACOSO, null);
		when(reporteRepository.findById(5L)).thenReturn(Optional.of(rep));
		when(reporteRepository.findByTipoContenidoAndContenidoIdAndEstado(TipoContenido.COMENTARIO, 60L,
				EstadoReporte.PENDIENTE)).thenReturn(List.of(rep));

		service.eliminarContenido("mod@test.com", 5L, null);

		verify(comentarioRepository).deleteById(60L);
		verify(resenaRepository, never()).deleteById(any());
		assertEquals(null, rep.getNotaModerador());
	}

	@Test
	void eliminarContenidoYaBorradoNoAvisaANadie() {
		when(resenaRepository.findById(50L)).thenReturn(Optional.empty());
		Reporte rep = new Reporte(1L, TipoContenido.RESENA, 50L, MotivoReporte.SPAM, null);
		when(reporteRepository.findById(5L)).thenReturn(Optional.of(rep));
		when(reporteRepository.findByTipoContenidoAndContenidoIdAndEstado(TipoContenido.RESENA, 50L,
				EstadoReporte.PENDIENTE)).thenReturn(List.of(rep));

		service.eliminarContenido("mod@test.com", 5L, null);

		verify(notificacionService, never()).crear(any(), any(), anyString(), anyString());
	}

	@Test
	void unUsuarioNormalNoPuedeEliminarContenido() {
		assertThrows(SecurityException.class, () -> service.eliminarContenido("alba@test.com", 5L, null));
		verify(resenaRepository, never()).deleteById(any());
	}

	@Test
	void eliminarUnReporteInexistenteLanzaNoSuchElement() {
		when(reporteRepository.findById(5L)).thenReturn(Optional.empty());

		assertThrows(NoSuchElementException.class, () -> service.eliminarContenido("mod@test.com", 5L, null));
	}

	@Test
	void eliminarContenidoDeUnReporteYaRevisadoLanzaError() {
		Reporte rep = new Reporte(1L, TipoContenido.RESENA, 50L, MotivoReporte.SPAM, null);
		rep.setEstado(EstadoReporte.RESUELTO);
		when(reporteRepository.findById(5L)).thenReturn(Optional.of(rep));

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> service.eliminarContenido("mod@test.com", 5L, null));

		assertEquals("Este reporte ya ha sido revisado", e.getMessage());
		verify(resenaRepository, never()).deleteById(any());
	}

	// ---------- Descartar ----------

	@Test
	void descartarDejaElContenidoYMarcaElReporteComoDescartado() {
		resenaDeJuan();
		Reporte rep = new Reporte(1L, TipoContenido.RESENA, 50L, MotivoReporte.SPAM, null);
		when(reporteRepository.findById(5L)).thenReturn(Optional.of(rep));

		ReporteResponse r = service.descartar("mod@test.com", 5L, "Es correcto");

		assertEquals("DESCARTADO", r.estado());
		verify(resenaRepository, never()).deleteById(any());
		verify(notificacionService, never()).crear(any(), any(), anyString(), anyString());
	}

	@Test
	void descartarUnReporteYaRevisadoLanzaError() {
		Reporte rep = new Reporte(1L, TipoContenido.RESENA, 50L, MotivoReporte.SPAM, null);
		rep.setEstado(EstadoReporte.DESCARTADO);
		when(reporteRepository.findById(5L)).thenReturn(Optional.of(rep));

		assertThrows(IllegalArgumentException.class, () -> service.descartar("mod@test.com", 5L, null));
	}

	@Test
	void unUsuarioNormalNoPuedeDescartar() {
		assertThrows(SecurityException.class, () -> service.descartar("alba@test.com", 5L, null));
	}
}
