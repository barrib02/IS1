package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.dto.LogroResponse;
import com.example.demo.dto.NivelResponse;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoUsuarioObra;
import com.example.demo.entity.InsigniaUsuario;
import com.example.demo.entity.Lista;
import com.example.demo.entity.LogroUsuario;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoLogro;
import com.example.demo.entity.TipoInsignia;
import com.example.demo.entity.TipoObra;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.EstadoUsuarioObraRepository;
import com.example.demo.repository.InsigniaUsuarioRepository;
import com.example.demo.repository.LikeValoracionRepository;
import com.example.demo.repository.ListaObraRepository;
import com.example.demo.repository.ListaRepository;
import com.example.demo.repository.LogroUsuarioRepository;
import com.example.demo.repository.ObraRepository;
import com.example.demo.repository.SeguimientoConsultasRepository;
import com.example.demo.repository.ValoracionRepository;

/**
 * Pruebas de LogroService (H9.3).
 * Caja negra: cada logro se concede al alcanzar su meta y no antes; no se duplica.
 * Caja blanca: cada métrica, el recorte del progreso a la meta y la captura de errores.
 */
class LogroServiceTest {

	private LogroUsuarioRepository logroRepository;
	private ValoracionRepository valoracionRepository;
	private EstadoUsuarioObraRepository estadoRepository;
	private ListaRepository listaRepository;
	private ListaObraRepository listaObraRepository;
	private LikeValoracionRepository likeRepository;
	private SeguimientoConsultasRepository seguimientoRepository;
	private InsigniaUsuarioRepository insigniaRepository;
	private ObraRepository obraRepository;
	private NivelService nivelService;
	private NotificacionService notificacionService;
	private PerfilService perfilService;
	private LogroService service;

	@BeforeEach
	void preparar() {
		logroRepository = mock(LogroUsuarioRepository.class);
		valoracionRepository = mock(ValoracionRepository.class);
		estadoRepository = mock(EstadoUsuarioObraRepository.class);
		listaRepository = mock(ListaRepository.class);
		listaObraRepository = mock(ListaObraRepository.class);
		likeRepository = mock(LikeValoracionRepository.class);
		seguimientoRepository = mock(SeguimientoConsultasRepository.class);
		insigniaRepository = mock(InsigniaUsuarioRepository.class);
		obraRepository = mock(ObraRepository.class);
		nivelService = mock(NivelService.class);
		notificacionService = mock(NotificacionService.class);
		perfilService = mock(PerfilService.class);

		service = new LogroService(logroRepository, valoracionRepository, estadoRepository, listaRepository,
				listaObraRepository, likeRepository, seguimientoRepository, insigniaRepository, obraRepository,
				nivelService, notificacionService, perfilService);

		when(nivelService.nivelDe(1L)).thenReturn(new NivelResponse(1, 0, 0, 100, 0));
		// Por defecto el logro es nuevo: la base de datos lo inserta (devuelve 1).
		when(logroRepository.insertarSiNoExiste(anyLong(), anyString())).thenReturn(1);
	}

	private <T> List<T> copias(Class<T> tipo, int n) {
		return new ArrayList<>(Collections.nCopies(n, mock(tipo)));
	}

	// Objetos reales (no mocks): así se pueden crear dentro de when(...).thenReturn(...).
	private Lista listaPublica(Long id, boolean publica) {
		Lista l = new Lista(1L, "Lista " + id, publica);
		ReflectionTestUtils.setField(l, "id", id);
		return l;
	}

	private Valoracion valoracion(Integer nota) {
		return new Valoracion(null, 1L, nota, 1L);
	}

	private Obra obra(long id, TipoObra tipo, boolean validada) {
		Obra o = new Obra();
		o.setId(id);
		o.setTipo(tipo);
		o.setValidada(validada);
		return o;
	}

	private EstadoUsuarioObra completada(long obraId, LocalDateTime fecha) {
		EstadoUsuarioObra e = new EstadoUsuarioObra(1L, obraId, EstadoObra.COMPLETADA);
		e.setFechaCompletada(fecha);
		return e;
	}

	private Set<TipoLogro> logrosGuardados(int veces) {
		ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
		verify(logroRepository, times(veces)).insertarSiNoExiste(eq(1L), captor.capture());
		return captor.getAllValues().stream().map(TipoLogro::valueOf).collect(Collectors.toSet());
	}

	// ---------- evaluar ----------

	@Test
	void sinActividadNoSeConcedeNingunLogro() {
		service.evaluar(1L);

		verify(logroRepository, never()).insertarSiNoExiste(anyLong(), anyString());
		verifyNoInteractions(notificacionService);
	}

	@Test
	void alLlegarALaMetaSeConcedeYSeAvisaAlUsuario() {
		when(listaRepository.findByUsuarioId(1L))
				.thenReturn(List.of(listaPublica(1L, true), listaPublica(2L, true), listaPublica(3L, true)));

		service.evaluar(1L);

		assertEquals(Set.of(TipoLogro.CURADOR), logrosGuardados(1));
		verify(notificacionService).crear(eq(1L), isNull(), eq("LOGRO"), contains("Curador"));
	}

	@Test
	void lasListasPrivadasNoCuentanParaCurador() {
		when(listaRepository.findByUsuarioId(1L)).thenReturn(List.of(listaPublica(1L, true), listaPublica(2L, true),
				listaPublica(3L, false), listaPublica(4L, false), listaPublica(5L, false)));

		service.evaluar(1L);

		verify(logroRepository, never()).insertarSiNoExiste(anyLong(), anyString());
	}

	@Test
	void unLogroYaConseguidoNoSeVuelveAConceder() {
		when(logroRepository.findByUsuarioId(1L)).thenReturn(List.of(new LogroUsuario(1L, TipoLogro.CURADOR)));
		when(listaRepository.findByUsuarioId(1L))
				.thenReturn(List.of(listaPublica(1L, true), listaPublica(2L, true), listaPublica(3L, true)));

		service.evaluar(1L);

		verify(logroRepository, never()).insertarSiNoExiste(anyLong(), anyString());
		verifyNoInteractions(notificacionService);
	}

	@Test
	void siElLogroYaSeHabiaInsertadoEnParaleloNoSeAvisaDosVeces() {
		when(listaRepository.findByUsuarioId(1L))
				.thenReturn(List.of(listaPublica(1L, true), listaPublica(2L, true), listaPublica(3L, true)));
		when(logroRepository.insertarSiNoExiste(1L, "CURADOR")).thenReturn(0);

		service.evaluar(1L);

		verifyNoInteractions(notificacionService);
	}

	@Test
	void unErrorAlEvaluarNoRompeLaAccionDelUsuario() {
		when(logroRepository.findByUsuarioId(1L)).thenThrow(new IllegalStateException("BD caída"));

		assertDoesNotThrow(() -> service.evaluar(1L));
	}

	// ---------- cada métrica ----------

	private void completadasDeTipos(TipoObra... tipos) {
		List<EstadoUsuarioObra> estados = new ArrayList<>();
		List<Obra> obras = new ArrayList<>();
		long id = 1;
		for (TipoObra t : tipos) {
			estados.add(completada(id, null));
			obras.add(obra(id, t, true));
			id++;
		}
		when(estadoRepository.findByUsuarioId(1L)).thenReturn(estados);
		when(obraRepository.findAllById(any())).thenReturn(obras);
	}

	@Test
	void todoterrenoExigeUnaObraCompletadaDeCadaTipo() {
		completadasDeTipos(TipoObra.LIBRO, TipoObra.PELICULA, TipoObra.SERIE, TipoObra.VIDEOJUEGO);

		service.evaluar(1L);

		assertEquals(Set.of(TipoLogro.TODOTERRENO), logrosGuardados(1));
	}

	@Test
	void conTresTiposNoHayTodoterreno() {
		completadasDeTipos(TipoObra.LIBRO, TipoObra.LIBRO, TipoObra.PELICULA, TipoObra.SERIE);

		service.evaluar(1L);

		verify(logroRepository, never()).insertarSiNoExiste(anyLong(), anyString());
	}

	@Test
	void soloCuentanLasObrasCompletadas() {
		EstadoUsuarioObra enCurso = new EstadoUsuarioObra(1L, 4L, EstadoObra.EN_CURSO);
		List<EstadoUsuarioObra> estados = List.of(completada(1L, null), completada(2L, null), completada(3L, null),
				enCurso);
		when(estadoRepository.findByUsuarioId(1L)).thenReturn(estados);
		when(obraRepository.findAllById(any())).thenReturn(List.of(obra(1L, TipoObra.LIBRO, true),
				obra(2L, TipoObra.PELICULA, true), obra(3L, TipoObra.SERIE, true), obra(4L, TipoObra.VIDEOJUEGO, true)));

		service.evaluar(1L);

		verify(logroRepository, never()).insertarSiNoExiste(anyLong(), anyString());
	}

	@Test
	void laConstanciaCuentaMesesDistintos() {
		when(estadoRepository.findByUsuarioId(1L)).thenReturn(List.of(completada(1L, LocalDateTime.of(2026, 9, 3, 10, 0)),
				completada(2L, LocalDateTime.of(2026, 10, 20, 10, 0)), completada(3L, LocalDateTime.of(2026, 12, 1, 10, 0))));
		when(obraRepository.findAllById(any())).thenReturn(List.of(obra(1L, TipoObra.LIBRO, true),
				obra(2L, TipoObra.LIBRO, true), obra(3L, TipoObra.LIBRO, true)));

		service.evaluar(1L);

		assertEquals(Set.of(TipoLogro.CONSTANTE_DE_VERDAD), logrosGuardados(1));
	}

	@Test
	void variasObrasEnElMismoMesCuentanComoUnSoloMes() {
		when(estadoRepository.findByUsuarioId(1L)).thenReturn(List.of(completada(1L, LocalDateTime.of(2026, 9, 3, 10, 0)),
				completada(2L, LocalDateTime.of(2026, 9, 20, 10, 0)), completada(3L, LocalDateTime.of(2026, 9, 28, 10, 0))));
		when(obraRepository.findAllById(any())).thenReturn(List.of(obra(1L, TipoObra.LIBRO, true),
				obra(2L, TipoObra.LIBRO, true), obra(3L, TipoObra.LIBRO, true)));

		service.evaluar(1L);

		verify(logroRepository, never()).insertarSiNoExiste(anyLong(), anyString());
	}

	@Test
	void criterioPropioExigeLasCincoNotasDistintas() {
		when(valoracionRepository.findByUsuarioId(1L)).thenReturn(
				List.of(valoracion(1), valoracion(2), valoracion(3), valoracion(4), valoracion(5), valoracion(5)));

		service.evaluar(1L);

		assertEquals(Set.of(TipoLogro.CRITERIO_PROPIO), logrosGuardados(1));
	}

	@Test
	void repetirLaMismaNotaNoDaCriterioPropio() {
		when(valoracionRepository.findByUsuarioId(1L)).thenReturn(List.of(valoracion(3), valoracion(3), valoracion(3),
				valoracion(3), valoracion(3), valoracion(3)));

		service.evaluar(1L);

		verify(logroRepository, never()).insertarSiNoExiste(anyLong(), anyString());
	}

	@Test
	void colaboradorCuentaSoloLasObrasPropiasValidadas() {
		when(obraRepository.findByAutorIdOrderByIdDesc(1L)).thenReturn(List.of(obra(1L, TipoObra.LIBRO, true),
				obra(2L, TipoObra.LIBRO, true), obra(3L, TipoObra.LIBRO, true), obra(4L, TipoObra.LIBRO, false)));

		service.evaluar(1L);

		assertEquals(Set.of(TipoLogro.COLABORADOR), logrosGuardados(1));
	}

	@Test
	void lasObrasSinValidarNoDanColaborador() {
		when(obraRepository.findByAutorIdOrderByIdDesc(1L)).thenReturn(List.of(obra(1L, TipoObra.LIBRO, true),
				obra(2L, TipoObra.LIBRO, true), obra(3L, TipoObra.LIBRO, false), obra(4L, TipoObra.LIBRO, false)));

		service.evaluar(1L);

		verify(logroRepository, never()).insertarSiNoExiste(anyLong(), anyString());
	}

	@Test
	void bibliotecarioSumaLasObrasDeTodasLasListas() {
		when(listaRepository.findByUsuarioId(1L)).thenReturn(List.of(listaPublica(1L, false), listaPublica(2L, false)));
		when(listaObraRepository.countByListaId(1L)).thenReturn(20L);
		when(listaObraRepository.countByListaId(2L)).thenReturn(10L);

		service.evaluar(1L);

		assertEquals(Set.of(TipoLogro.BIBLIOTECARIO), logrosGuardados(1));
	}

	@Test
	void popularSeConsigueConLosMeGustaRecibidos() {
		when(likeRepository.contarRecibidosPorUsuario(1L)).thenReturn(15L);

		service.evaluar(1L);

		assertEquals(Set.of(TipoLogro.POPULAR), logrosGuardados(1));
	}

	@Test
	void unMeGustaMenosNoBastaParaPopular() {
		when(likeRepository.contarRecibidosPorUsuario(1L)).thenReturn(14L);

		service.evaluar(1L);

		verify(logroRepository, never()).insertarSiNoExiste(anyLong(), anyString());
	}

	@Test
	void influyenteSeConsigueConDiezSeguidores() {
		when(seguimientoRepository.countBySeguidoId(1L)).thenReturn(10L);

		service.evaluar(1L);

		assertEquals(Set.of(TipoLogro.INFLUYENTE), logrosGuardados(1));
	}

	@Test
	void elNivel5DaVeteranoYElNivel10TambienLeyenda() {
		when(nivelService.nivelDe(1L)).thenReturn(new NivelResponse(5, 1000, 1000, 1500, 0));
		service.evaluar(1L);
		assertEquals(Set.of(TipoLogro.VETERANO), logrosGuardados(1));

		reset(logroRepository);
		when(logroRepository.insertarSiNoExiste(anyLong(), anyString())).thenReturn(1);
		when(nivelService.nivelDe(1L)).thenReturn(new NivelResponse(10, 4500, 4500, 5500, 0));
		service.evaluar(1L);
		assertEquals(Set.of(TipoLogro.VETERANO, TipoLogro.LEYENDA), logrosGuardados(2));
	}

	@Test
	void conDiezInsigniasHayCazainsigniasYConTodasTambienCompletista() {
		when(insigniaRepository.findByUsuarioId(1L)).thenReturn(copias(InsigniaUsuario.class, 10));
		service.evaluar(1L);
		assertEquals(Set.of(TipoLogro.CAZAINSIGNIAS), logrosGuardados(1));

		reset(logroRepository);
		when(logroRepository.insertarSiNoExiste(anyLong(), anyString())).thenReturn(1);
		when(insigniaRepository.findByUsuarioId(1L))
				.thenReturn(copias(InsigniaUsuario.class, TipoInsignia.values().length));
		service.evaluar(1L);
		assertEquals(Set.of(TipoLogro.CAZAINSIGNIAS, TipoLogro.COMPLETISTA), logrosGuardados(2));
	}

	@Test
	void cumpliendoTodoSeConcedenTodosLosLogros() {
		completadasDeTipos(TipoObra.LIBRO, TipoObra.PELICULA, TipoObra.SERIE, TipoObra.VIDEOJUEGO);
		when(estadoRepository.findByUsuarioId(1L)).thenReturn(List.of(
				completada(1L, LocalDateTime.of(2026, 8, 1, 0, 0)), completada(2L, LocalDateTime.of(2026, 9, 1, 0, 0)),
				completada(3L, LocalDateTime.of(2026, 10, 1, 0, 0)), completada(4L, LocalDateTime.of(2026, 11, 1, 0, 0))));
		when(valoracionRepository.findByUsuarioId(1L)).thenReturn(
				List.of(valoracion(1), valoracion(2), valoracion(3), valoracion(4), valoracion(5)));
		when(obraRepository.findByAutorIdOrderByIdDesc(1L)).thenReturn(List.of(obra(10L, TipoObra.LIBRO, true),
				obra(11L, TipoObra.LIBRO, true), obra(12L, TipoObra.LIBRO, true)));
		when(listaRepository.findByUsuarioId(1L))
				.thenReturn(List.of(listaPublica(1L, true), listaPublica(2L, true), listaPublica(3L, true)));
		when(listaObraRepository.countByListaId(anyLong())).thenReturn(10L);
		when(likeRepository.contarRecibidosPorUsuario(1L)).thenReturn(15L);
		when(seguimientoRepository.countBySeguidoId(1L)).thenReturn(10L);
		when(nivelService.nivelDe(1L)).thenReturn(new NivelResponse(10, 4500, 4500, 5500, 0));
		when(insigniaRepository.findByUsuarioId(1L))
				.thenReturn(copias(InsigniaUsuario.class, TipoInsignia.values().length));

		service.evaluar(1L);

		assertEquals(Set.of(TipoLogro.values()), logrosGuardados(TipoLogro.values().length));
	}

	// ---------- misLogros ----------

	private Usuario usuario(Long id) {
		Usuario u = new Usuario();
		ReflectionTestUtils.setField(u, "id", id);
		return u;
	}

	@Test
	void misLogrosDevuelveTodosIndicandoCualesTengo() {
		when(perfilService.obtenerUsuarioPorEmail("a@test.com")).thenReturn(usuario(1L));
		when(listaRepository.findByUsuarioId(1L)).thenReturn(List.of(listaPublica(1L, true), listaPublica(2L, true)));

		List<LogroResponse> logros = service.misLogros("a@test.com");

		assertEquals(TipoLogro.values().length, logros.size());
		verify(nivelService).sincronizar(1L);
		LogroResponse curador = logros.stream().filter(l -> l.codigo().equals("CURADOR")).findFirst().orElseThrow();
		assertFalse(curador.conseguido());
		assertNull(curador.fecha());
		assertEquals(2, curador.progreso());
		assertEquals(3, curador.meta());
	}

	@Test
	void misLogrosRecortaElProgresoALaMetaYMarcaLosConseguidos() {
		when(perfilService.obtenerUsuarioPorEmail("a@test.com")).thenReturn(usuario(1L));
		when(listaRepository.findByUsuarioId(1L)).thenReturn(List.of(listaPublica(1L, true), listaPublica(2L, true),
				listaPublica(3L, true), listaPublica(4L, true), listaPublica(5L, true)));
		// 1ª lectura: antes de evaluar; 2ª lectura: ya con el logro guardado.
		when(logroRepository.findByUsuarioId(1L)).thenReturn(List.of())
				.thenReturn(List.of(new LogroUsuario(1L, TipoLogro.CURADOR)));

		List<LogroResponse> logros = service.misLogros("a@test.com");

		LogroResponse curador = logros.stream().filter(l -> l.codigo().equals("CURADOR")).findFirst().orElseThrow();
		assertTrue(curador.conseguido());
		assertNotNull(curador.fecha());
		assertEquals(3, curador.progreso());
		assertEquals("Curador", curador.nombre());
	}

	// ---------- TipoLogro ----------

	@Test
	void todosLosLogrosTienenDatosCompletosYMetaPositiva() {
		for (TipoLogro t : TipoLogro.values()) {
			assertFalse(t.getNombre().isBlank(), t.name());
			assertFalse(t.getDescripcion().isBlank(), t.name());
			assertFalse(t.getIcono().isBlank(), t.name());
			assertNotNull(t.getMetrica(), t.name());
			assertTrue(t.getMeta() > 0, t.name());
		}
	}
}
