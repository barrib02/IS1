package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.dto.ObraEnvioResponse;
import com.example.demo.dto.ObraRequest;
import com.example.demo.dto.SearchResultDTO;
import com.example.demo.dto.ValidacionResponse;
import com.example.demo.entity.Creador;
import com.example.demo.entity.EstadoValidacion;
import com.example.demo.entity.GeneroObra;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.ObraRepository;
import com.example.demo.repository.UsuarioRepository;

/**
 * Pruebas complementarias de ObraService (búsqueda, similares, alta, edición,
 * consulta de validación, moderación y portada).
 *
 * Caja negra: se comprueba qué devuelve o qué excepción lanza cada operación según
 * la entrada (datos válidos, vacíos, demasiado largos, usuario sin permiso).
 * Caja blanca: se recorren las ramas internas (cada combinación de búsqueda, obras
 * sin género, relleno por tipo, obra antigua sin autor, autor frente a moderador).
 */
class ObraServiceFlujosTest {

	private ObraRepository obras;
	private PerfilService perfil;
	private NotificacionService notificaciones;
	private UsuarioRepository usuarios;
	private CloudinaryService cloudinary;
	private ObraService servicio;

	@BeforeEach
	void preparar() {
		obras = mock(ObraRepository.class);
		perfil = mock(PerfilService.class);
		notificaciones = mock(NotificacionService.class);
		usuarios = mock(UsuarioRepository.class);
		cloudinary = mock(CloudinaryService.class);
		servicio = new ObraService(obras, perfil, notificaciones, usuarios, cloudinary);
		when(obras.save(any(Obra.class))).thenAnswer(i -> i.getArgument(0));
	}

	// ---------- Utilidades ----------

	private Usuario usuario(Long id, String nombre) {
		// Usuario real (no un mock) para poder usarlo dentro de when(...).thenReturn(...).
		Usuario u = new Usuario();
		ReflectionTestUtils.setField(u, "id", id);
		u.setNombre(nombre);
		return u;
	}

	private Obra obra(Long id, Long autorId) {
		Obra o = new Obra();
		o.setId(id);
		o.setTitulo("Obra " + id);
		o.setAutor("Autor");
		o.setDescripcion("Desc");
		o.setTipo(TipoObra.LIBRO);
		o.setAutorId(autorId);
		o.setEstadoValidacion(EstadoValidacion.VALIDADA);
		o.setValidada(true);
		return o;
	}

	private ObraRequest peticion(String titulo, String tipo, List<String> generos) {
		ObraRequest r = new ObraRequest();
		r.setTitulo(titulo);
		r.setAutor("Autor");
		r.setDescripcion("Desc");
		r.setTipo(tipo);
		r.setGeneros(generos);
		return r;
	}

	// ---------- Búsqueda y consulta ----------

	@Test
	void buscarPorTituloYTipoUsaLaConsultaCombinada() {
		when(obras.findByTituloContainingIgnoreCaseAndTipo(eq("dune"), eq(TipoObra.LIBRO), any(Pageable.class)))
				.thenReturn(List.of(new Obra()));

		assertEquals(1, servicio.buscar("dune", TipoObra.LIBRO).size());
	}

	@Test
	void buscarSoloPorTituloIgnoraElTipo() {
		when(obras.findByTituloContainingIgnoreCase(eq("dune"), any(Pageable.class))).thenReturn(List.of(new Obra()));

		assertEquals(1, servicio.buscar("dune", null).size());
		verify(obras, never()).findByTipo(any(), any(Pageable.class));
	}

	@Test
	void buscarSoloPorTipoCuandoElTituloEstaEnBlanco() {
		when(obras.findByTipo(eq(TipoObra.SERIE), any(Pageable.class))).thenReturn(List.of(new Obra(), new Obra()));

		assertEquals(2, servicio.buscar("   ", TipoObra.SERIE).size());
	}

	@Test
	void consultasSimplesDelegansEnElRepositorio() {
		when(obras.findAll()).thenReturn(List.of(new Obra()));
		when(obras.findByTituloContainingIgnoreCase("a")).thenReturn(List.of(new Obra(), new Obra()));
		when(obras.findTop5ByTituloStartingWithIgnoreCase("a")).thenReturn(List.of(new Obra()));

		assertEquals(1, servicio.getObras().size());
		assertEquals(2, servicio.buscarPorTitulo("a").size());
		assertEquals(1, servicio.obtenerSugerencias("a").size());
	}

	@Test
	void obtenerPorIdDevuelveLaObraONullSiNoExiste() {
		Obra o = obra(1L, null);
		when(obras.findConGenerosById(1L)).thenReturn(Optional.of(o));
		when(obras.findConGenerosById(2L)).thenReturn(Optional.empty());

		assertSame(o, servicio.obtenerPorId(1L));
		assertNull(servicio.obtenerPorId(2L));
	}

	// ---------- Obras similares ----------

	@Test
	void similaresDeUnaObraInexistenteLanzaExcepcion() {
		when(obras.findConGenerosById(9L)).thenReturn(Optional.empty());

		assertThrows(NoSuchElementException.class, () -> servicio.obtenerObrasSimilares(9L));
	}

	@Test
	void similaresPorGeneroSeDevuelvenEnElOrdenDelRepositorio() {
		Obra base = obra(1L, null);
		base.setGeneros(new HashSet<>(Set.of(GeneroObra.FANTASIA)));
		Obra a = obra(2L, null);
		Obra b = obra(3L, null);
		when(obras.findConGenerosById(1L)).thenReturn(Optional.of(base));
		when(obras.buscarSimilaresOrdenadas(any(), eq(1L), any(Pageable.class)))
				.thenReturn(List.of(new Object[] { 3L }, new Object[] { 2L }));
		when(obras.findAllById(any())).thenReturn(List.of(a, b));
		// Con 2 resultados se completa por tipo; no hay más candidatas.
		when(obras.findByTipo(eq(TipoObra.LIBRO), any(Pageable.class))).thenReturn(List.of());

		List<Obra> r = servicio.obtenerObrasSimilares(1L);

		assertEquals(List.of(3L, 2L), r.stream().map(Obra::getId).toList());
	}

	@Test
	void similaresSeCompletanConObrasRecientesVisiblesDelMismoTipo() {
		Obra base = obra(1L, null);
		base.setGeneros(new HashSet<>());
		Obra externa = obra(2L, null);
		externa.setValidada(false);
		externa.setFuenteApi("TMDB");
		Obra pendiente = obra(3L, 7L);
		pendiente.setValidada(false);
		Obra validada = obra(4L, 7L);
		when(obras.findConGenerosById(1L)).thenReturn(Optional.of(base));
		when(obras.findByTipo(eq(TipoObra.LIBRO), any(Pageable.class)))
				.thenReturn(List.of(base, externa, pendiente, validada));

		List<Obra> r = servicio.obtenerObrasSimilares(1L);

		// Se excluye la propia obra y la pendiente sin fuente externa.
		assertEquals(List.of(2L, 4L), r.stream().map(Obra::getId).toList());
	}

	@Test
	void similaresSinGenerosNiTipoDevuelveListaVacia() {
		Obra base = obra(1L, null);
		base.setTipo(null);
		base.setGeneros(null);
		when(obras.findConGenerosById(1L)).thenReturn(Optional.of(base));

		assertTrue(servicio.obtenerObrasSimilares(1L).isEmpty());
	}

	@Test
	void similaresConGenerosIndicanLosGenerosCompartidos() {
		Obra base = obra(1L, null);
		base.setGeneros(new HashSet<>(Set.of(GeneroObra.FANTASIA, GeneroObra.DRAMA)));
		Obra otra = obra(2L, null);
		otra.setFuenteApi("TMDB");
		otra.setIdExterno("55");
		otra.setImagenUrl("http://img");
		otra.setGeneros(new HashSet<>(Set.of(GeneroObra.FANTASIA, GeneroObra.ROMANCE)));
		when(obras.findConGenerosById(1L)).thenReturn(Optional.of(base));
		when(obras.buscarSimilaresOrdenadas(any(), eq(1L), any(Pageable.class)))
				.thenReturn(List.<Object[]>of(new Object[] { 2L }));
		when(obras.findAllById(any())).thenReturn(List.of(otra));

		List<SearchResultDTO> r = servicio.obtenerSimilaresConGeneros(1L);

		assertEquals(1, r.size());
		assertEquals(List.of("FANTASIA"), r.get(0).getGenerosCompartidos());
		assertEquals("TMDB", r.get(0).getFuenteApi());
		assertEquals("55", r.get(0).getIdExterno());
		assertEquals("http://img", r.get(0).getImagenUrl());
	}

	@Test
	void similaresConGenerosDeUnaObraInexistenteLanzaExcepcion() {
		when(obras.findConGenerosById(9L)).thenReturn(Optional.empty());

		assertThrows(NoSuchElementException.class, () -> servicio.obtenerSimilaresConGeneros(9L));
	}

	// ---------- Alta ----------

	@Test
	void crearDejaLaObraPendienteYGuardaElAutor() {
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));

		Obra o = servicio.crear("a@a.com", peticion("  Dune ", "libro", List.of("fantasia", " ", "drama")));

		assertEquals("Dune", o.getTitulo());
		assertEquals(TipoObra.LIBRO, o.getTipo());
		assertEquals(5L, o.getAutorId());
		assertEquals(EstadoValidacion.PENDIENTE, o.getEstadoValidacion());
		assertFalse(o.isValidada());
		assertEquals(Set.of(GeneroObra.FANTASIA, GeneroObra.DRAMA), o.getGeneros());
	}

	@Test
	void crearSinGenerosNoToca() {
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));

		Obra o = servicio.crear("a@a.com", peticion("Dune", "LIBRO", null));

		assertTrue(o.getGeneros() == null || o.getGeneros().isEmpty());
	}

	@Test
	void crearConTituloDemasiadoLargoFalla() {
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));
		String largo = "x".repeat(256);

		assertThrows(IllegalArgumentException.class,
				() -> servicio.crear("a@a.com", peticion(largo, "LIBRO", null)));
		verify(obras, never()).save(any());
	}

	@Test
	void crearConTituloNuloFalla() {
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));

		assertThrows(IllegalArgumentException.class, () -> servicio.crear("a@a.com", peticion(null, "LIBRO", null)));
	}

	@Test
	void crearSinTipoOConTipoInvalidoFalla() {
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));

		assertThrows(IllegalArgumentException.class, () -> servicio.crear("a@a.com", peticion("Dune", null, null)));
		assertThrows(IllegalArgumentException.class, () -> servicio.crear("a@a.com", peticion("Dune", "  ", null)));
		assertThrows(IllegalArgumentException.class,
				() -> servicio.crear("a@a.com", peticion("Dune", "PODCAST", null)));
	}

	@Test
	void crearConGeneroInexistenteFalla() {
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> servicio.crear("a@a.com", peticion("Dune", "LIBRO", List.of("INVENTADO"))));
		assertTrue(e.getMessage().contains("INVENTADO"));
	}

	@Test
	void crearConMasDeCincoGenerosFalla() {
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));
		List<String> seis = List.of("FANTASIA", "TERROR", "ROMANCE", "CRIMEN", "DRAMA", "COMEDIA");

		assertThrows(IllegalArgumentException.class,
				() -> servicio.crear("a@a.com", peticion("Dune", "LIBRO", seis)));
	}

	// ---------- Edición ----------

	@Test
	void unModeradorQueEditaNoRevalidaLaObraDeOtro() {
		Obra o = obra(1L, 5L);
		when(obras.findById(1L)).thenReturn(Optional.of(o));
		when(perfil.obtenerUsuarioPorEmail("mod@a.com")).thenReturn(usuario(99L, "Mod"));
		when(perfil.esModerador("mod@a.com")).thenReturn(true);

		Obra r = servicio.editar("mod@a.com", 1L, peticion("Otro título", "LIBRO", null));

		assertEquals("Otro título", r.getTitulo());
		assertEquals(EstadoValidacion.VALIDADA, r.getEstadoValidacion());
		assertTrue(r.isValidada());
	}

	@Test
	void editarUnaObraInexistenteLanzaExcepcion() {
		when(obras.findById(1L)).thenReturn(Optional.empty());

		assertThrows(NoSuchElementException.class,
				() -> servicio.editar("a@a.com", 1L, peticion("X", "LIBRO", null)));
	}

	@Test
	void siElAutorCambiaSoloLosGenerosTambienVuelveAPendiente() {
		Obra o = obra(1L, 5L);
		o.setGeneros(new HashSet<>(Set.of(GeneroObra.FANTASIA)));
		o.setJustificacionModeracion("ok");
		when(obras.findById(1L)).thenReturn(Optional.of(o));
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));

		Obra r = servicio.editar("a@a.com", 1L, peticion("Obra 1", "LIBRO", List.of("DRAMA")));

		assertEquals(EstadoValidacion.PENDIENTE, r.getEstadoValidacion());
		assertNull(r.getJustificacionModeracion());
	}

	@Test
	void siElFormularioNoEnviaGenerosSeConservanLosQueTenia() {
		Obra o = obra(1L, 5L);
		o.setGeneros(new HashSet<>(Set.of(GeneroObra.FANTASIA)));
		when(obras.findById(1L)).thenReturn(Optional.of(o));
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));

		Obra r = servicio.editar("a@a.com", 1L, peticion("Obra 1", "LIBRO", null));

		assertEquals(Set.of(GeneroObra.FANTASIA), r.getGeneros());
		assertEquals(EstadoValidacion.VALIDADA, r.getEstadoValidacion());
	}

	// ---------- Mis obras y consulta de validación ----------

	@Test
	void misObrasDevuelveLasObrasDelUsuarioConSuEstado() {
		Usuario u = usuario(5L, "Ana");
		Obra o = obra(1L, 5L);
		o.setEstadoValidacion(null);
		o.setTipo(null);
		o.setImagenUrl("http://img");
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(u);
		when(obras.findByAutorIdOrderByIdDesc(5L)).thenReturn(List.of(o));

		List<ObraEnvioResponse> r = servicio.misObras("a@a.com");

		assertEquals(1, r.size());
		assertEquals("PENDIENTE", r.get(0).getEstadoValidacion());
		assertEquals("", r.get(0).getTipo());
		assertEquals("Ana", r.get(0).getEnviadaPor());
		assertEquals("http://img", r.get(0).getImagenUrl());
	}

	@Test
	void elAutorPuedeConsultarElEstadoDeSuObra() {
		Obra o = obra(1L, 5L);
		o.setEstadoValidacion(EstadoValidacion.RECHAZADA);
		o.setJustificacionModeracion("Faltan datos");
		when(obras.findById(1L)).thenReturn(Optional.of(o));
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));

		ValidacionResponse r = servicio.consultarValidacion("a@a.com", 1L);

		assertEquals("RECHAZADA", r.getEstado());
		assertEquals("Faltan datos", r.getJustificacion());
	}

	@Test
	void unModeradorPuedeConsultarElEstadoDeCualquierObra() {
		Obra o = obra(1L, 5L);
		when(obras.findById(1L)).thenReturn(Optional.of(o));
		when(perfil.obtenerUsuarioPorEmail("mod@a.com")).thenReturn(usuario(99L, "Mod"));
		when(perfil.esModerador("mod@a.com")).thenReturn(true);

		assertEquals("VALIDADA", servicio.consultarValidacion("mod@a.com", 1L).getEstado());
	}

	@Test
	void otroUsuarioNoPuedeConsultarElEstado() {
		when(obras.findById(1L)).thenReturn(Optional.of(obra(1L, 5L)));
		when(perfil.obtenerUsuarioPorEmail("x@a.com")).thenReturn(usuario(8L, "X"));

		assertThrows(SecurityException.class, () -> servicio.consultarValidacion("x@a.com", 1L));
	}

	// ---------- Moderación ----------

	@Test
	void listarParaModerarExigeSerModerador() {
		when(perfil.esModerador("x@a.com")).thenReturn(false);

		assertThrows(SecurityException.class, () -> servicio.listarParaModerar("x@a.com", EstadoValidacion.PENDIENTE));
		verify(obras, never()).findByEstadoValidacionOrderByIdAsc(any());
	}

	@Test
	void listarParaModerarIncluyeElNombreDelAutor() {
		Obra con = obra(1L, 5L);
		Obra antigua = obra(2L, null);
		Usuario autor = usuario(5L, "Ana");
		when(perfil.esModerador("mod@a.com")).thenReturn(true);
		when(obras.findByEstadoValidacionOrderByIdAsc(EstadoValidacion.PENDIENTE)).thenReturn(List.of(con, antigua));
		when(usuarios.findAllById(any())).thenReturn(List.of(autor));

		List<ObraEnvioResponse> r = servicio.listarParaModerar("mod@a.com", EstadoValidacion.PENDIENTE);

		assertEquals(2, r.size());
		assertEquals("Ana", r.get(0).getEnviadaPor());
		assertNull(r.get(1).getEnviadaPor());
	}

	@Test
	void validarSinNotaNoLaAnadeAlMensaje() {
		Obra o = obra(1L, 5L);
		o.setEstadoValidacion(EstadoValidacion.PENDIENTE);
		o.setValidada(false);
		when(perfil.esModerador("mod@a.com")).thenReturn(true);
		when(obras.findById(1L)).thenReturn(Optional.of(o));

		Obra r = servicio.validar("mod@a.com", 1L, "   ");

		assertTrue(r.isValidada());
		assertNull(r.getJustificacionModeracion());
		verify(notificaciones).crear(5L, 1L, "OBRA_VALIDADA", "Tu obra \"Obra 1\" ha sido validada.");
	}

	@Test
	void validarConNotaLaIncluyeEnLaNotificacion() {
		Obra o = obra(1L, 5L);
		when(perfil.esModerador("mod@a.com")).thenReturn(true);
		when(obras.findById(1L)).thenReturn(Optional.of(o));

		servicio.validar("mod@a.com", 1L, "Muy bien");

		verify(notificaciones).crear(eq(5L), eq(1L), eq("OBRA_VALIDADA"), org.mockito.ArgumentMatchers.contains("Muy bien"));
	}

	@Test
	void validarUnaObraAntiguaSinAutorNoNotifica() {
		when(perfil.esModerador("mod@a.com")).thenReturn(true);
		when(obras.findById(1L)).thenReturn(Optional.of(obra(1L, null)));

		servicio.validar("mod@a.com", 1L, null);

		verify(notificaciones, never()).crear(anyLong(), anyLong(), anyString(), anyString());
	}

	@Test
	void unaJustificacionDemasiadoLargaSeRechaza() {
		when(perfil.esModerador("mod@a.com")).thenReturn(true);
		String larga = "x".repeat(1001);

		assertThrows(IllegalArgumentException.class, () -> servicio.validar("mod@a.com", 1L, larga));
		assertThrows(IllegalArgumentException.class, () -> servicio.rechazar("mod@a.com", 1L, larga));
	}

	@Test
	void validarUnaObraInexistenteLanzaExcepcion() {
		when(perfil.esModerador("mod@a.com")).thenReturn(true);
		when(obras.findById(1L)).thenReturn(Optional.empty());

		assertThrows(NoSuchElementException.class, () -> servicio.validar("mod@a.com", 1L, null));
	}

	@Test
	void rechazarDejaLaObraComoNoValidada() {
		Obra o = obra(1L, 5L);
		when(perfil.esModerador("mod@a.com")).thenReturn(true);
		when(obras.findById(1L)).thenReturn(Optional.of(o));

		Obra r = servicio.rechazar("mod@a.com", 1L, "Duplicada");

		assertEquals(EstadoValidacion.RECHAZADA, r.getEstadoValidacion());
		assertFalse(r.isValidada());
	}

	// ---------- Obras del mismo creador ----------

	@Test
	void obrasDelMismoCreadorDeUnaObraInexistenteLanzaExcepcion() {
		when(obras.findById(1L)).thenReturn(Optional.empty());

		assertThrows(NoSuchElementException.class, () -> servicio.obtenerObrasMismoCreador(1L));
	}

	@Test
	void obrasDelMismoCreadorSinCreadorDevuelveListaVacia() {
		when(obras.findById(1L)).thenReturn(Optional.of(obra(1L, null)));

		assertTrue(servicio.obtenerObrasMismoCreador(1L).isEmpty());
	}

	@Test
	void obrasDelMismoCreadorConsultaPorElCreador() {
		Obra o = obra(1L, null);
		Creador c = mock(Creador.class);
		doReturn(7L).when(c).getId();
		o.setCreador(c);
		when(obras.findById(1L)).thenReturn(Optional.of(o));
		when(obras.findTop5ByCreadorIdAndIdNotOrderByIdDesc(7L, 1L)).thenReturn(List.of(obra(2L, null)));

		assertEquals(1, servicio.obtenerObrasMismoCreador(1L).size());
	}

	// ---------- Portada ----------

	@Test
	void actualizarImagenDeUnaObraDeApiExternaFalla() {
		Obra o = obra(1L, 5L);
		o.setFuenteApi("TMDB");
		when(obras.findById(1L)).thenReturn(Optional.of(o));
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));

		assertThrows(IllegalArgumentException.class,
				() -> servicio.actualizarImagen("a@a.com", 1L, mock(MultipartFile.class)));
	}

	@Test
	void actualizarImagenSinPermisoFalla() {
		when(obras.findById(1L)).thenReturn(Optional.of(obra(1L, 5L)));
		when(perfil.obtenerUsuarioPorEmail("x@a.com")).thenReturn(usuario(8L, "X"));

		assertThrows(SecurityException.class,
				() -> servicio.actualizarImagen("x@a.com", 1L, mock(MultipartFile.class)));
	}

	@Test
	void siElAutorCambiaLaPortadaLaObraVuelveARevision() throws IOException {
		MultipartFile archivo = mock(MultipartFile.class);
		Obra o = obra(1L, 5L);
		o.setJustificacionModeracion("ok");
		when(obras.findById(1L)).thenReturn(Optional.of(o));
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L, "Ana"));
		when(cloudinary.subirImagenObra(archivo, "goodreads-plus/obras")).thenReturn("http://nueva");

		Obra r = servicio.actualizarImagen("a@a.com", 1L, archivo);

		assertEquals("http://nueva", r.getImagenUrl());
		assertEquals(EstadoValidacion.PENDIENTE, r.getEstadoValidacion());
		assertNull(r.getJustificacionModeracion());
	}

	@Test
	void siUnModeradorCambiaLaPortadaLaObraSigueValidada() throws IOException {
		MultipartFile archivo = mock(MultipartFile.class);
		when(obras.findById(1L)).thenReturn(Optional.of(obra(1L, 5L)));
		when(perfil.obtenerUsuarioPorEmail("mod@a.com")).thenReturn(usuario(99L, "Mod"));
		when(perfil.esModerador("mod@a.com")).thenReturn(true);
		when(cloudinary.subirImagenObra(archivo, "goodreads-plus/obras")).thenReturn("http://nueva");

		Obra r = servicio.actualizarImagen("mod@a.com", 1L, archivo);

		assertEquals(EstadoValidacion.VALIDADA, r.getEstadoValidacion());
		assertEquals("http://nueva", r.getImagenUrl());
	}
}
