package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.SocialDTOs;
import com.example.demo.dto.UsuarioBusquedaDTO;
import com.example.demo.entity.Notificacion;
import com.example.demo.entity.PrivacidadPerfil;
import com.example.demo.entity.Seguimiento;
import com.example.demo.entity.SolicitudSeguimiento;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.NotificacionSeguimientoRepository;
import com.example.demo.repository.SeguimientoConsultasRepository;
import com.example.demo.repository.SolicitudSeguimientoRepository;
import com.example.demo.repository.UsuarioRepository;

class SocialServiceTest {

	private static final String TIPO = "SOLICITUD_SEGUIMIENTO";

	private UsuarioRepository usuarios;
	private SeguimientoConsultasRepository seguimientos;
	private SolicitudSeguimientoRepository solicitudes;
	private NotificacionSeguimientoRepository notificaciones;

	private SocialService service;

	// Usuario que tiene la sesión iniciada (id 1).
	private Usuario yo;

	@BeforeEach
	void preparar() {
		usuarios = mock(UsuarioRepository.class);
		seguimientos = mock(SeguimientoConsultasRepository.class);
		solicitudes = mock(SolicitudSeguimientoRepository.class);
		notificaciones = mock(NotificacionSeguimientoRepository.class);

		service = new SocialService(usuarios, seguimientos, solicitudes, notificaciones);
		org.springframework.test.util.ReflectionTestUtils.setField(service, "preferencias", preferenciasQueSiempreAvisan());

		yo = crearUsuario(1L, "Alba", "alba@test.com", PrivacidadPerfil.PUBLICO);
		when(usuarios.findByEmail("alba@test.com")).thenReturn(Optional.of(yo));
	}

	// Usuario no tiene setId(), así que lo asignamos por reflexión.
	private Usuario crearUsuario(Long id, String nombre, String email, PrivacidadPerfil privacidad) {
		Usuario u = new Usuario(nombre, email, "HASH");
		ReflectionTestUtils.setField(u, "id", id);
		u.setPrivacidadPerfil(privacidad);
		return u;
	}

	// Otro usuario (id 2) que el repositorio encuentra por id.
	private Usuario otro(PrivacidadPerfil privacidad) {
		Usuario u = crearUsuario(2L, "Juan", "juan@test.com", privacidad);
		when(usuarios.findById(2L)).thenReturn(Optional.of(u));
		return u;
	}

	// =====================================================
	// VER EL PERFIL DE OTRO USUARIO
	// =====================================================

	@Test
	void vistaDePerfilPublicoMuestraTodo() {

		Usuario juan = otro(PrivacidadPerfil.PUBLICO);
		juan.setBiografia("Me gustan los libros");

		when(seguimientos.countBySeguidoId(2L)).thenReturn(3L);
		when(seguimientos.countBySeguidorId(2L)).thenReturn(5L);

		SocialDTOs.Vista vista = service.vista("alba@test.com", 2L);

		assertEquals("Juan", vista.nombre());
		assertEquals("Me gustan los libros", vista.biografia());
		assertEquals(3L, vista.numeroSeguidores());
		assertEquals(5L, vista.numeroSeguidos());
		assertTrue(vista.puedeVerTodo());
		assertEquals("PUBLICO", vista.privacidadPerfil());
		assertFalse(vista.requiereSolicitud());
		assertEquals("NO_SIGUE", vista.relacion());
	}

	@Test
	void vistaDeSoloAmigosSinSeguirOcultaElContenido() {

		Usuario juan = otro(PrivacidadPerfil.SOLO_AMIGOS);
		juan.setBiografia("Solo para amigos");

		when(seguimientos.countBySeguidoId(2L)).thenReturn(7L);

		SocialDTOs.Vista vista = service.vista("alba@test.com", 2L);

		// Se ve lo básico y el número de seguidores...
		assertEquals("Solo para amigos", vista.biografia());
		assertEquals(7L, vista.numeroSeguidores());

		// ...pero no el resto.
		assertFalse(vista.puedeVerTodo());
		assertNull(vista.privacidadPerfil());
		assertTrue(vista.requiereSolicitud());
		assertEquals("NO_SIGUE", vista.relacion());
	}

	@Test
	void vistaDeSoloAmigosConSolicitudEnviadaSigueBloqueada() {

		otro(PrivacidadPerfil.SOLO_AMIGOS);
		when(solicitudes.existsBySolicitanteIdAndDestinatarioId(1L, 2L)).thenReturn(true);

		SocialDTOs.Vista vista = service.vista("alba@test.com", 2L);

		assertEquals("SOLICITUD_ENVIADA", vista.relacion());
		assertFalse(vista.puedeVerTodo());
	}

	@Test
	void vistaDeSoloAmigosAceptadoMuestraTodo() {

		otro(PrivacidadPerfil.SOLO_AMIGOS);
		when(seguimientos.existsBySeguidorIdAndSeguidoId(1L, 2L)).thenReturn(true);

		SocialDTOs.Vista vista = service.vista("alba@test.com", 2L);

		assertEquals("SIGUE", vista.relacion());
		assertTrue(vista.puedeVerTodo());
		assertEquals("SOLO_AMIGOS", vista.privacidadPerfil());
	}

	@Test
	void vistaDePerfilPrivadoLanzaForbidden() {

		otro(PrivacidadPerfil.PRIVADO);

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> service.vista("alba@test.com", 2L));

		assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
	}

	@Test
	void vistaDelPropioPerfilEsPropioAunqueSeaPrivado() {

		yo.setPrivacidadPerfil(PrivacidadPerfil.PRIVADO);
		when(usuarios.findById(1L)).thenReturn(Optional.of(yo));

		SocialDTOs.Vista vista = service.vista("alba@test.com", 1L);

		assertEquals("PROPIO", vista.relacion());
		assertTrue(vista.puedeVerTodo());
	}

	@Test
	void vistaDeUsuarioInexistenteLanzaError() {

		when(usuarios.findById(99L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> service.vista("alba@test.com", 99L));
	}

	// =====================================================
	// SEGUIDORES Y SEGUIDOS
	// =====================================================

	@Test
	void seguidoresDePerfilPublicoDevuelveLaLista() {

		Usuario juan = otro(PrivacidadPerfil.PUBLICO);

		when(seguimientos.findBySeguidoId(2L)).thenReturn(List.of(new Seguimiento(yo, juan)));

		List<UsuarioBusquedaDTO> resultado = service.seguidores("alba@test.com", 2L);

		assertEquals(1, resultado.size());
		assertEquals("Alba", resultado.get(0).getNombre());
		assertEquals(1L, resultado.get(0).getId());
	}

	@Test
	void seguidosDePerfilPublicoDevuelveLaLista() {

		Usuario juan = otro(PrivacidadPerfil.PUBLICO);
		Usuario carlos = crearUsuario(3L, "Carlos", "carlos@test.com", PrivacidadPerfil.PUBLICO);

		when(seguimientos.findBySeguidorId(2L)).thenReturn(List.of(new Seguimiento(juan, carlos)));

		List<UsuarioBusquedaDTO> resultado = service.seguidos("alba@test.com", 2L);

		assertEquals(1, resultado.size());
		assertEquals("Carlos", resultado.get(0).getNombre());
	}

	@Test
	void seguidoresDeSoloAmigosSinAccesoLanzaForbidden() {

		otro(PrivacidadPerfil.SOLO_AMIGOS);

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> service.seguidores("alba@test.com", 2L));

		assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
		verify(seguimientos, never()).findBySeguidoId(anyLong());
	}

	@Test
	void seguidosDeSoloAmigosSinAccesoLanzaForbidden() {

		otro(PrivacidadPerfil.SOLO_AMIGOS);

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> service.seguidos("alba@test.com", 2L));

		assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
		verify(seguimientos, never()).findBySeguidorId(anyLong());
	}

	@Test
	void seguidoresDeSoloAmigosAceptadoDevuelveLaLista() {

		Usuario juan = otro(PrivacidadPerfil.SOLO_AMIGOS);

		when(seguimientos.existsBySeguidorIdAndSeguidoId(1L, 2L)).thenReturn(true);
		when(seguimientos.findBySeguidoId(2L)).thenReturn(List.of(new Seguimiento(yo, juan)));

		assertEquals(1, service.seguidores("alba@test.com", 2L).size());
	}

	@Test
	void seguidoresDePerfilPrivadoLanzaForbidden() {

		otro(PrivacidadPerfil.PRIVADO);

		assertThrows(ResponseStatusException.class, () -> service.seguidores("alba@test.com", 2L));
	}

	// =====================================================
	// SEGUIR
	// =====================================================

	@Test
	void seguirCuentaPublicaCreaElSeguimientoDirectamente() {

		Usuario juan = otro(PrivacidadPerfil.PUBLICO);

		String resultado = service.seguir("alba@test.com", 2L);

		assertEquals("SIGUE", resultado);

		ArgumentCaptor<Seguimiento> captor = ArgumentCaptor.forClass(Seguimiento.class);
		verify(seguimientos).save(captor.capture());

		assertSame(yo, captor.getValue().getSeguidor());
		assertSame(juan, captor.getValue().getSeguido());

		// En una cuenta pública no hay solicitud, pero sí un aviso de "nuevo seguidor".
		verify(solicitudes, never()).save(any());

		ArgumentCaptor<Notificacion> aviso = ArgumentCaptor.forClass(Notificacion.class);
		verify(notificaciones).save(aviso.capture());
		assertEquals("NUEVO_SEGUIDOR", aviso.getValue().getTipo());
		assertEquals(juan.getId(), aviso.getValue().getUsuarioId());
		assertEquals(yo.getId(), aviso.getValue().getEmisorId());
	}

	@Test
	void seguirSoloAmigosCreaSolicitudYNotificacion() {

		otro(PrivacidadPerfil.SOLO_AMIGOS);

		String resultado = service.seguir("alba@test.com", 2L);

		assertEquals("SOLICITUD_ENVIADA", resultado);

		// No se crea el seguimiento hasta que el otro acepte.
		verify(seguimientos, never()).save(any());

		ArgumentCaptor<SolicitudSeguimiento> solicitud = ArgumentCaptor.forClass(SolicitudSeguimiento.class);
		verify(solicitudes).save(solicitud.capture());
		assertEquals(1L, solicitud.getValue().getSolicitanteId());
		assertEquals(2L, solicitud.getValue().getDestinatarioId());

		ArgumentCaptor<Notificacion> aviso = ArgumentCaptor.forClass(Notificacion.class);
		verify(notificaciones).save(aviso.capture());
		assertEquals(2L, aviso.getValue().getUsuarioId());
		assertEquals(1L, aviso.getValue().getEmisorId());
		assertEquals(TIPO, aviso.getValue().getTipo());
		assertEquals("Alba quiere seguirte", aviso.getValue().getMensaje());
	}

	@Test
	void seguirSoloAmigosDosVecesNoDuplicaLaSolicitud() {

		otro(PrivacidadPerfil.SOLO_AMIGOS);
		when(solicitudes.existsBySolicitanteIdAndDestinatarioId(1L, 2L)).thenReturn(true);

		String resultado = service.seguir("alba@test.com", 2L);

		assertEquals("SOLICITUD_ENVIADA", resultado);
		verify(solicitudes, never()).save(any());
		verify(notificaciones, never()).save(any());
	}

	@Test
	void seguirSiYaSigueNoGuardaNada() {

		otro(PrivacidadPerfil.PUBLICO);
		when(seguimientos.existsBySeguidorIdAndSeguidoId(1L, 2L)).thenReturn(true);

		assertEquals("SIGUE", service.seguir("alba@test.com", 2L));

		verify(seguimientos, never()).save(any());
	}

	@Test
	void seguirPerfilPrivadoLanzaForbidden() {

		otro(PrivacidadPerfil.PRIVADO);

		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> service.seguir("alba@test.com", 2L));

		assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
		verify(seguimientos, never()).save(any());
		verify(solicitudes, never()).save(any());
	}

	@Test
	void noPermiteSeguirseASiMismo() {

		when(usuarios.findById(1L)).thenReturn(Optional.of(yo));

		assertThrows(IllegalArgumentException.class, () -> service.seguir("alba@test.com", 1L));

		verify(seguimientos, never()).save(any());
	}

	@Test
	void seguirUsuarioInexistenteLanzaError() {

		when(usuarios.findById(99L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> service.seguir("alba@test.com", 99L));
	}

	// =====================================================
	// DEJAR DE SEGUIR / CANCELAR SOLICITUD
	// =====================================================

	@Test
	void dejarDeSeguirBorraSeguimientoSolicitudYAvisos() {

		Usuario juan = otro(PrivacidadPerfil.SOLO_AMIGOS);

		Seguimiento seguimiento = new Seguimiento(yo, juan);
		SolicitudSeguimiento solicitud = new SolicitudSeguimiento(1L, 2L);
		List<Notificacion> avisos = List.of(new Notificacion(2L, null, TIPO, "Alba quiere seguirte"));

		when(seguimientos.findBySeguidorIdAndSeguidoId(1L, 2L)).thenReturn(Optional.of(seguimiento));
		when(solicitudes.findBySolicitanteIdAndDestinatarioId(1L, 2L)).thenReturn(Optional.of(solicitud));
		when(notificaciones.findByUsuarioIdAndEmisorIdAndTipo(2L, 1L, TIPO)).thenReturn(avisos);

		String resultado = service.dejarDeSeguir("alba@test.com", 2L);

		assertEquals("NO_SIGUE", resultado);
		verify(seguimientos).delete(seguimiento);
		verify(solicitudes).delete(solicitud);
		verify(notificaciones).deleteAll(avisos);
	}

	@Test
	void cancelarSolicitudPendienteBorraSoloLaSolicitud() {

		SolicitudSeguimiento solicitud = new SolicitudSeguimiento(1L, 2L);

		when(solicitudes.findBySolicitanteIdAndDestinatarioId(1L, 2L)).thenReturn(Optional.of(solicitud));

		service.dejarDeSeguir("alba@test.com", 2L);

		verify(solicitudes).delete(solicitud);
		verify(seguimientos, never()).delete(any());
	}

	@Test
	void dejarDeSeguirSinNadaQueBorrarNoFalla() {

		String resultado = assertDoesNotThrow(() -> service.dejarDeSeguir("alba@test.com", 2L));

		assertEquals("NO_SIGUE", resultado);
		verify(seguimientos, never()).delete(any());
		verify(solicitudes, never()).delete(any());
	}

	// =====================================================
	// SOLICITUDES RECIBIDAS
	// =====================================================

	@Test
	void solicitudesRecibidasIndicanSiLeSigoDeVuelta() {

		Usuario juan = crearUsuario(2L, "Juan", "juan@test.com", PrivacidadPerfil.PUBLICO);
		Usuario carlos = crearUsuario(3L, "Carlos", "carlos@test.com", PrivacidadPerfil.PUBLICO);

		when(usuarios.findById(2L)).thenReturn(Optional.of(juan));
		when(usuarios.findById(3L)).thenReturn(Optional.of(carlos));

		when(solicitudes.findByDestinatarioIdOrderByFechaDesc(1L))
				.thenReturn(List.of(new SolicitudSeguimiento(2L, 1L), new SolicitudSeguimiento(3L, 1L)));

		// A Juan ya le sigo; a Carlos no.
		when(seguimientos.existsBySeguidorIdAndSeguidoId(1L, 2L)).thenReturn(true);

		List<SocialDTOs.Solicitud> resultado = service.solicitudesRecibidas("alba@test.com");

		assertEquals(2, resultado.size());

		assertEquals("Juan", resultado.get(0).nombre());
		assertTrue(resultado.get(0).loSigo());

		assertEquals("Carlos", resultado.get(1).nombre());
		assertFalse(resultado.get(1).loSigo());
	}

	@Test
	void sinSolicitudesDevuelveListaVacia() {

		assertTrue(service.solicitudesRecibidas("alba@test.com").isEmpty());
	}

	// =====================================================
	// ACEPTAR / RECHAZAR
	// =====================================================

	@Test
	void aceptarCreaElSeguimientoBorraLaSolicitudYLosAvisos() {

		Usuario juan = otro(PrivacidadPerfil.PUBLICO);

		SolicitudSeguimiento solicitud = new SolicitudSeguimiento(2L, 1L);
		List<Notificacion> avisos = List.of(new Notificacion(1L, null, TIPO, "Juan quiere seguirte"));

		when(solicitudes.findBySolicitanteIdAndDestinatarioId(2L, 1L)).thenReturn(Optional.of(solicitud));
		when(notificaciones.findByUsuarioIdAndEmisorIdAndTipo(1L, 2L, TIPO)).thenReturn(avisos);

		service.aceptar("alba@test.com", 2L);

		// El solicitante pasa a seguirme a mí (no al revés).
		ArgumentCaptor<Seguimiento> captor = ArgumentCaptor.forClass(Seguimiento.class);
		verify(seguimientos).save(captor.capture());
		assertSame(juan, captor.getValue().getSeguidor());
		assertSame(yo, captor.getValue().getSeguido());

		verify(solicitudes).delete(solicitud);
		verify(notificaciones).deleteAll(avisos);
	}

	@Test
	void aceptarNoDuplicaUnSeguimientoQueYaExiste() {

		otro(PrivacidadPerfil.PUBLICO);

		SolicitudSeguimiento solicitud = new SolicitudSeguimiento(2L, 1L);

		when(solicitudes.findBySolicitanteIdAndDestinatarioId(2L, 1L)).thenReturn(Optional.of(solicitud));
		when(seguimientos.existsBySeguidorIdAndSeguidoId(2L, 1L)).thenReturn(true);

		service.aceptar("alba@test.com", 2L);

		verify(seguimientos, never()).save(any());
		verify(solicitudes).delete(solicitud);
	}

	@Test
	void aceptarSinSolicitudLanzaError() {

		otro(PrivacidadPerfil.PUBLICO);

		assertThrows(IllegalArgumentException.class, () -> service.aceptar("alba@test.com", 2L));

		verify(seguimientos, never()).save(any());
	}

	@Test
	void rechazarBorraLaSolicitudSinCrearSeguimiento() {

		SolicitudSeguimiento solicitud = new SolicitudSeguimiento(2L, 1L);
		List<Notificacion> avisos = List.of(new Notificacion(1L, null, TIPO, "Juan quiere seguirte"));

		when(solicitudes.findBySolicitanteIdAndDestinatarioId(2L, 1L)).thenReturn(Optional.of(solicitud));
		when(notificaciones.findByUsuarioIdAndEmisorIdAndTipo(1L, 2L, TIPO)).thenReturn(avisos);

		service.rechazar("alba@test.com", 2L);

		verify(solicitudes).delete(solicitud);
		verify(notificaciones).deleteAll(avisos);
		verify(seguimientos, never()).save(any());
	}

	@Test
	void rechazarSinSolicitudNoFalla() {

		assertDoesNotThrow(() -> service.rechazar("alba@test.com", 2L));

		verify(solicitudes, never()).delete(any());
	}

	// El servicio recibe las preferencias por @Autowired en un campo; en estas pruebas
	// sin Spring lo asignamos a mano con unas preferencias que siempre permiten el aviso.
	private static com.example.demo.service.PreferenciasNotificacionService preferenciasQueSiempreAvisan() {
		com.example.demo.service.PreferenciasNotificacionService p = org.mockito.Mockito
				.mock(com.example.demo.service.PreferenciasNotificacionService.class);
		org.mockito.Mockito.when(p.permite(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyString()))
				.thenReturn(true);
		return p;
	}
}
