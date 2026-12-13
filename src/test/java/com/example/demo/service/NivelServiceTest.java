package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.dto.NivelResponse;
import com.example.demo.entity.AccionPuntos;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoUsuarioObra;
import com.example.demo.entity.Lista;
import com.example.demo.entity.PuntosUsuario;
import com.example.demo.entity.Resena;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.EstadoUsuarioObraRepository;
import com.example.demo.repository.ListaRepository;
import com.example.demo.repository.PuntosUsuarioRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.ValoracionRepository;

/**
 * Pruebas de NivelService (H9.2).
 * Caja negra: los umbrales de nivel (0, 100, 300, 600...) y los puntos de cada acción.
 * Caja blanca: ramas de otorgar (datos nulos, ya concedido) y de sincronizar (claves existentes, obras nulas).
 */
class NivelServiceTest {

	private PuntosUsuarioRepository puntosRepository;
	private PerfilService perfilService;
	private ValoracionRepository valoracionRepository;
	private ResenaRepository resenaRepository;
	private ListaRepository listaRepository;
	private EstadoUsuarioObraRepository estadoRepository;
	private NivelService service;

	@BeforeEach
	void preparar() {
		puntosRepository = mock(PuntosUsuarioRepository.class);
		perfilService = mock(PerfilService.class);
		valoracionRepository = mock(ValoracionRepository.class);
		resenaRepository = mock(ResenaRepository.class);
		listaRepository = mock(ListaRepository.class);
		estadoRepository = mock(EstadoUsuarioObraRepository.class);
		service = new NivelService(puntosRepository, perfilService, valoracionRepository, resenaRepository,
				listaRepository, estadoRepository);
	}

	// ---------- umbrales ----------

	@Test
	void losUmbralesDeNivelSon0_100_300_600_1000() {
		assertEquals(0, NivelService.puntosParaNivel(1));
		assertEquals(100, NivelService.puntosParaNivel(2));
		assertEquals(300, NivelService.puntosParaNivel(3));
		assertEquals(600, NivelService.puntosParaNivel(4));
		assertEquals(1000, NivelService.puntosParaNivel(5));
	}

	@Test
	void elNivelSeCalculaEnLosLimites() {
		assertEquals(1, NivelService.nivelPara(0));
		assertEquals(1, NivelService.nivelPara(99));
		assertEquals(2, NivelService.nivelPara(100));
		assertEquals(2, NivelService.nivelPara(299));
		assertEquals(3, NivelService.nivelPara(300));
		assertEquals(4, NivelService.nivelPara(600));
		assertEquals(5, NivelService.nivelPara(1000));
	}

	@Test
	void lasAccionesDanLosPuntosDelBacklog() {
		assertEquals(2, AccionPuntos.ESTADO.getPuntos());
		assertEquals(5, AccionPuntos.VALORACION.getPuntos());
		assertEquals(15, AccionPuntos.RESENA.getPuntos());
		assertEquals(10, AccionPuntos.LISTA.getPuntos());
		assertEquals(20, AccionPuntos.COMPLETADA.getPuntos());
	}

	// ---------- otorgar ----------

	@Test
	void otorgarSinUsuarioOSinReferenciaNoHaceNada() {
		assertFalse(service.otorgar(null, AccionPuntos.VALORACION, "1"));
		assertFalse(service.otorgar(1L, AccionPuntos.VALORACION, null));
		verifyNoInteractions(puntosRepository);
	}

	@Test
	void otorgarInsertaLosPuntosLaPrimeraVez() {
		when(puntosRepository.insertarSiNoExiste(1L, "VALORACION:5", 5)).thenReturn(1);

		assertTrue(service.otorgar(1L, AccionPuntos.VALORACION, "5"));

		verify(puntosRepository).insertarSiNoExiste(1L, "VALORACION:5", 5);
	}

	@Test
	void otorgarNoRepiteLosPuntosDeLaMismaAccion() {
		// La base de datos devuelve 0 filas insertadas cuando la clave ya existía.
		when(puntosRepository.insertarSiNoExiste(1L, "RESENA:9", 15)).thenReturn(0);

		assertFalse(service.otorgar(1L, AccionPuntos.RESENA, "9"));
	}

	// ---------- nivelDe ----------

	@Test
	void sinPuntosSeEmpiezaEnNivel1() {
		when(puntosRepository.totalPuntos(1L)).thenReturn(0L);

		NivelResponse n = service.nivelDe(1L);

		assertEquals(1, n.nivel());
		assertEquals(0, n.puntos());
		assertEquals(0, n.puntosNivelActual());
		assertEquals(100, n.puntosSiguienteNivel());
		assertEquals(0, n.progreso());
	}

	@Test
	void elProgresoEsElPorcentajeDentroDelNivel() {
		when(puntosRepository.totalPuntos(1L)).thenReturn(150L);

		NivelResponse n = service.nivelDe(1L);

		assertEquals(2, n.nivel());
		assertEquals(100, n.puntosNivelActual());
		assertEquals(300, n.puntosSiguienteNivel());
		assertEquals(25, n.progreso());
	}

	@Test
	void alLlegarAlUmbralSubeDeNivelConProgresoCero() {
		when(puntosRepository.totalPuntos(1L)).thenReturn(300L);

		NivelResponse n = service.nivelDe(1L);

		assertEquals(3, n.nivel());
		assertEquals(0, n.progreso());
	}

	// ---------- miNivel y sincronizar ----------

	private Usuario usuario(Long id) {
		Usuario u = new Usuario();
		ReflectionTestUtils.setField(u, "id", id);
		return u;
	}

	private Valoracion valoracion(Long obraId) {
		Valoracion v = mock(Valoracion.class);
		when(v.getObraId()).thenReturn(obraId);
		return v;
	}

	private Resena resena(Long obraId) {
		Resena r = mock(Resena.class);
		when(r.getObraId()).thenReturn(obraId);
		return r;
	}

	private Lista lista(Long id) {
		Lista l = mock(Lista.class);
		when(l.getId()).thenReturn(id);
		return l;
	}

	@Test
	void sincronizarConcedeLoQueElUsuarioYaHabiaHecho() {
		when(puntosRepository.findByUsuarioId(1L)).thenReturn(List.of());
		Valoracion v = valoracion(10L);
		Resena r = resena(10L);
		Lista l = lista(7L);
		when(valoracionRepository.findByUsuarioId(1L)).thenReturn(List.of(v));
		when(resenaRepository.findByUsuarioId(1L)).thenReturn(List.of(r));
		when(listaRepository.findByUsuarioId(1L)).thenReturn(List.of(l));
		when(estadoRepository.findByUsuarioId(1L)).thenReturn(List.of(
				new EstadoUsuarioObra(1L, 10L, EstadoObra.COMPLETADA), new EstadoUsuarioObra(1L, 11L, EstadoObra.EN_CURSO)));

		service.sincronizar(1L);

		ArgumentCaptor<String> claves = ArgumentCaptor.forClass(String.class);
		ArgumentCaptor<Integer> puntos = ArgumentCaptor.forClass(Integer.class);
		verify(puntosRepository, times(6)).insertarSiNoExiste(eq(1L), claves.capture(), puntos.capture());
		assertEquals(Set.of("VALORACION:10", "RESENA:10", "LISTA:7", "ESTADO:10", "COMPLETADA:10", "ESTADO:11"),
				Set.copyOf(claves.getAllValues()));
		assertEquals(5 + 15 + 10 + 2 + 20 + 2, puntos.getAllValues().stream().mapToInt(Integer::intValue).sum());
	}

	@Test
	void sincronizarNoDuplicaLosPuntosYaConcedidos() {
		when(puntosRepository.findByUsuarioId(1L)).thenReturn(List.of(new PuntosUsuario(1L, "VALORACION:10", 5)));
		Valoracion v = valoracion(10L);
		when(valoracionRepository.findByUsuarioId(1L)).thenReturn(List.of(v));

		service.sincronizar(1L);

		verify(puntosRepository, never()).insertarSiNoExiste(anyLong(), anyString(), anyInt());
	}

	@Test
	void sincronizarIgnoraLasAccionesSinReferencia() {
		when(puntosRepository.findByUsuarioId(1L)).thenReturn(List.of());
		Valoracion v = valoracion(null);
		when(valoracionRepository.findByUsuarioId(1L)).thenReturn(List.of(v));

		service.sincronizar(1L);

		verify(puntosRepository, never()).insertarSiNoExiste(anyLong(), anyString(), anyInt());
	}

	@Test
	void miNivelSincronizaYDevuelveElNivel() {
		when(perfilService.obtenerUsuarioPorEmail("a@test.com")).thenReturn(usuario(1L));
		when(puntosRepository.totalPuntos(1L)).thenReturn(120L);

		NivelResponse n = service.miNivel("a@test.com");

		assertEquals(2, n.nivel());
		verify(puntosRepository).findByUsuarioId(1L);
		verify(valoracionRepository).findByUsuarioId(1L);
	}
}
