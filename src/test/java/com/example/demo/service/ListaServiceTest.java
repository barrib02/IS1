package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.dto.ListaConObraResponse;
import com.example.demo.dto.ListaDetalleResponse;
import com.example.demo.dto.ListaResponse;
import com.example.demo.entity.Lista;
import com.example.demo.entity.ListaObra;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.ListaObraRepository;
import com.example.demo.repository.ListaRepository;
import com.example.demo.repository.ObraRepository;
import com.example.demo.repository.UsuarioRepository;

/**
 * Pruebas unitarias de ListaService (H1.6 y H1.7).
 *
 * Caja negra: los casos salen de los criterios de aceptación (crear, modificar, eliminar
 * listas, añadir y quitar obras, y ver una lista pública o privada).
 * Caja blanca: se recorren las ramas del código (nombre vacío o demasiado largo, lista
 * de otro usuario, obra inexistente o repetida, lista privada ajena...).
 */
class ListaServiceTest {

	private ListaRepository listaRepository;
	private ListaObraRepository listaObraRepository;
	private ObraRepository obraRepository;
	private PerfilService perfilService;
	private UsuarioRepository usuarioRepository;

	private ListaService service;

	private Usuario yo;
	private Usuario otro;

	@BeforeEach
	void preparar() {
		listaRepository = mock(ListaRepository.class);
		listaObraRepository = mock(ListaObraRepository.class);
		obraRepository = mock(ObraRepository.class);
		perfilService = mock(PerfilService.class);
		usuarioRepository = mock(UsuarioRepository.class);

		service = new ListaService(listaRepository, listaObraRepository, obraRepository, perfilService,
				usuarioRepository);

		yo = usuario(1L, "Alba");
		otro = usuario(2L, "Juan");

		when(perfilService.obtenerUsuarioPorEmail("alba@test.com")).thenReturn(yo);
		when(usuarioRepository.findById(1L)).thenReturn(Optional.of(yo));
		when(usuarioRepository.findById(2L)).thenReturn(Optional.of(otro));
		
		ReflectionTestUtils.setField(service, "actividadService", mock(ActividadService.class));
	}

	private Usuario usuario(Long id, String nombre) {
		Usuario u = mock(Usuario.class);
		when(u.getId()).thenReturn(id);
		when(u.getNombre()).thenReturn(nombre);
		return u;
	}

	private Lista lista(Long id, Long usuarioId, String nombre, boolean publica) {
		Lista l = new Lista(usuarioId, nombre, publica);
		ReflectionTestUtils.setField(l, "id", id);
		return l;
	}

	// ---------- Crear ----------

	@Test
	void crearGuardaLaListaConElNombreLimpioYDevuelveSuResumen() {
		when(listaRepository.save(any(Lista.class))).thenAnswer(inv -> inv.getArgument(0));

		ListaResponse r = service.crear("alba@test.com", "  Favoritas  ", "Mis pelis", true);

		assertEquals("Favoritas", r.getNombre());
		assertEquals("Mis pelis", r.getDescripcion());
		assertTrue(r.isPublica());
		assertEquals("Alba", r.getCreador());
	}

	@Test
	void crearConNombreVacioLanzaError() {
		assertThrows(IllegalArgumentException.class, () -> service.crear("alba@test.com", "   ", null, false));
		verify(listaRepository, never()).save(any());
	}

	@Test
	void crearConNombreNuloLanzaError() {
		assertThrows(IllegalArgumentException.class, () -> service.crear("alba@test.com", null, null, false));
	}

	@Test
	void crearConNombreDeMasDe100CaracteresLanzaError() {
		String largo = "a".repeat(101);
		assertThrows(IllegalArgumentException.class, () -> service.crear("alba@test.com", largo, null, false));
	}

	@Test
	void crearConNombreDeExactamente100CaracteresEsValido() {
		when(listaRepository.save(any(Lista.class))).thenAnswer(inv -> inv.getArgument(0));
		String limite = "a".repeat(100);

		ListaResponse r = service.crear("alba@test.com", limite, null, false);

		assertEquals(100, r.getNombre().length());
	}

	// ---------- Consultar ----------

	@Test
	void misListasDevuelveSoloLasDelUsuario() {
		when(listaRepository.findByUsuarioId(1L))
				.thenReturn(List.of(lista(10L, 1L, "Una", false), lista(11L, 1L, "Otra", true)));

		List<ListaResponse> r = service.misListas("alba@test.com");

		assertEquals(2, r.size());
		assertEquals("Una", r.get(0).getNombre());
	}

	@Test
	void listasPublicasDeUsuarioIgnoraLasPrivadas() {
		when(listaRepository.findByUsuarioId(2L))
				.thenReturn(List.of(lista(20L, 2L, "Publica", true), lista(21L, 2L, "Privada", false)));

		List<ListaResponse> r = service.listasPublicasDeUsuario(2L);

		assertEquals(1, r.size());
		assertEquals("Publica", r.get(0).getNombre());
	}

	@Test
	void obtenerListaPropiaPrivadaLaMuestraConSusObras() {
		Lista l = lista(10L, 1L, "Mia", false);
		when(listaRepository.findById(10L)).thenReturn(Optional.of(l));
		when(listaObraRepository.findByListaId(10L)).thenReturn(List.of(new ListaObra(10L, 5L)));

		Obra obra = new Obra();
		obra.setId(5L);
		obra.setTitulo("Dune");
		obra.setTipo(TipoObra.LIBRO);
		when(obraRepository.findAllById(List.of(5L))).thenReturn(List.of(obra));

		ListaDetalleResponse r = service.obtenerLista("alba@test.com", 10L);

		assertTrue(r.isMia());
		assertEquals(1, r.getObras().size());
		assertEquals("Dune", r.getObras().get(0).getTitulo());
		assertEquals("Alba", r.getCreador());
	}

	@Test
	void obtenerListaPrivadaDeOtroUsuarioRespondeComoSiNoExistiera() {
		when(listaRepository.findById(20L)).thenReturn(Optional.of(lista(20L, 2L, "Secreta", false)));

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> service.obtenerLista("alba@test.com", 20L));

		assertEquals("Lista no encontrada", e.getMessage());
	}

	@Test
	void obtenerListaPublicaDeOtroUsuarioLaMuestraSinSerMia() {
		when(listaRepository.findById(20L)).thenReturn(Optional.of(lista(20L, 2L, "Abierta", true)));
		when(listaObraRepository.findByListaId(20L)).thenReturn(List.of());
		when(obraRepository.findAllById(List.of())).thenReturn(List.of());

		ListaDetalleResponse r = service.obtenerLista("alba@test.com", 20L);

		assertFalse(r.isMia());
		assertEquals("Juan", r.getCreador());
	}

	@Test
	void obtenerListaInexistenteLanzaError() {
		when(listaRepository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> service.obtenerLista("alba@test.com", 99L));
	}

	// ---------- Modificar y eliminar ----------

	@Test
	void modificarCambiaNombreVisibilidadYDescripcion() {
		Lista l = lista(10L, 1L, "Vieja", false);
		when(listaRepository.findById(10L)).thenReturn(Optional.of(l));
		when(listaRepository.save(l)).thenReturn(l);

		ListaResponse r = service.modificar("alba@test.com", 10L, " Nueva ", "Desc", true);

		assertEquals("Nueva", r.getNombre());
		assertTrue(r.isPublica());
		assertEquals("Desc", r.getDescripcion());
	}

	@Test
	void modificarListaAjenaLanzaErrorYNoGuarda() {
		when(listaRepository.findById(20L)).thenReturn(Optional.of(lista(20L, 2L, "De Juan", true)));

		assertThrows(IllegalArgumentException.class, () -> service.modificar("alba@test.com", 20L, "X", null, false));
		verify(listaRepository, never()).save(any());
	}

	@Test
	void eliminarBorraLasObrasAsociadasYLaLista() {
		Lista l = lista(10L, 1L, "Mia", false);
		when(listaRepository.findById(10L)).thenReturn(Optional.of(l));

		service.eliminar("alba@test.com", 10L);

		verify(listaObraRepository).deleteByListaId(10L);
		verify(listaRepository).delete(l);
	}

	@Test
	void eliminarListaAjenaLanzaErrorYNoBorra() {
		when(listaRepository.findById(20L)).thenReturn(Optional.of(lista(20L, 2L, "De Juan", true)));

		assertThrows(IllegalArgumentException.class, () -> service.eliminar("alba@test.com", 20L));
		verify(listaRepository, never()).delete(any());
	}

	// ---------- Obras de una lista (H1.7) ----------

	@Test
	void anadirObraGuardaLaRelacion() {
		when(listaRepository.findById(10L)).thenReturn(Optional.of(lista(10L, 1L, "Mia", false)));
		when(obraRepository.existsById(5L)).thenReturn(true);
		when(listaObraRepository.existsByListaIdAndObraId(10L, 5L)).thenReturn(false);
		when(listaObraRepository.countByListaId(10L)).thenReturn(1L);

		ListaResponse r = service.anadirObra("alba@test.com", 10L, 5L);

		verify(listaObraRepository).save(any(ListaObra.class));
		assertEquals(1L, r.getNumeroObras());
	}

	@Test
	void anadirObraInexistenteLanzaError() {
		when(listaRepository.findById(10L)).thenReturn(Optional.of(lista(10L, 1L, "Mia", false)));
		when(obraRepository.existsById(5L)).thenReturn(false);

		assertThrows(IllegalArgumentException.class, () -> service.anadirObra("alba@test.com", 10L, 5L));
		verify(listaObraRepository, never()).save(any());
	}

	@Test
	void anadirObraQueYaEstaEnLaListaLanzaError() {
		when(listaRepository.findById(10L)).thenReturn(Optional.of(lista(10L, 1L, "Mia", false)));
		when(obraRepository.existsById(5L)).thenReturn(true);
		when(listaObraRepository.existsByListaIdAndObraId(10L, 5L)).thenReturn(true);

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> service.anadirObra("alba@test.com", 10L, 5L));

		assertEquals("La obra ya está en esta lista", e.getMessage());
		verify(listaObraRepository, never()).save(any());
	}

	@Test
	void anadirObraEnListaAjenaLanzaError() {
		when(listaRepository.findById(20L)).thenReturn(Optional.of(lista(20L, 2L, "De Juan", true)));

		assertThrows(IllegalArgumentException.class, () -> service.anadirObra("alba@test.com", 20L, 5L));
	}

	@Test
	void quitarObraBorraLaRelacion() {
		when(listaRepository.findById(10L)).thenReturn(Optional.of(lista(10L, 1L, "Mia", false)));
		when(listaObraRepository.existsByListaIdAndObraId(10L, 5L)).thenReturn(true);

		service.quitarObra("alba@test.com", 10L, 5L);

		verify(listaObraRepository).deleteByListaIdAndObraId(10L, 5L);
	}

	@Test
	void quitarObraQueNoEstaEnLaListaLanzaError() {
		when(listaRepository.findById(10L)).thenReturn(Optional.of(lista(10L, 1L, "Mia", false)));
		when(listaObraRepository.existsByListaIdAndObraId(10L, 5L)).thenReturn(false);

		assertThrows(IllegalArgumentException.class, () -> service.quitarObra("alba@test.com", 10L, 5L));
		verify(listaObraRepository, never()).deleteByListaIdAndObraId(any(), any());
	}

	@Test
	void listasParaObraIndicaEnCualesYaEstaLaObra() {
		when(listaRepository.findByUsuarioId(1L))
				.thenReturn(List.of(lista(10L, 1L, "Con", false), lista(11L, 1L, "Sin", false)));
		when(listaObraRepository.existsByListaIdAndObraId(10L, 5L)).thenReturn(true);
		when(listaObraRepository.existsByListaIdAndObraId(11L, 5L)).thenReturn(false);

		List<ListaConObraResponse> r = service.listasParaObra("alba@test.com", 5L);

		assertTrue(r.get(0).isContieneObra());
		assertFalse(r.get(1).isContieneObra());
	}

	// ---------- Listas públicas y búsqueda ----------

	@Test
	void obtenerListasPublicasDevuelveLasPublicas() {
		when(listaRepository.findByPublicaTrue()).thenReturn(List.of(lista(20L, 2L, "Abierta", true)));

		List<ListaResponse> r = service.obtenerListasPublicas();

		assertEquals(1, r.size());
		assertEquals("Juan", r.get(0).getCreador());
	}

	@Test
	void buscarListasUsaElTextoDeBusqueda() {
		when(listaRepository.findByPublicaTrueAndNombreContainingIgnoreCase("ab"))
				.thenReturn(List.of(lista(20L, 2L, "Abierta", true)));

		assertEquals(1, service.buscarListas("ab").size());
	}

	@Test
	void sugerenciasDeListasDevuelvenLasCoincidencias() {
		when(listaRepository.findTop5ByPublicaTrueAndNombreStartingWithIgnoreCase("ab"))
				.thenReturn(List.of(lista(20L, 2L, "Abierta", true)));

		assertEquals(1, service.obtenerSugerenciasListas("ab").size());
	}

	@Test
	void siElCreadorNoExisteSeMuestraComoDesconocido() {
		when(listaRepository.findByPublicaTrue()).thenReturn(List.of(lista(30L, 3L, "Huerfana", true)));
		when(usuarioRepository.findById(3L)).thenReturn(Optional.empty());

		assertEquals("Desconocido", service.obtenerListasPublicas().get(0).getCreador());
	}
}
