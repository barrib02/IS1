package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.entity.Notificacion;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.NotificacionRepository;

/**
 * Pruebas de NotificacionService (H5.1 / H5.4: crear, listar y marcar notificaciones).
 *
 * Caja negra: se comprueba qué devuelve cada operación (crear, listar, contar, marcar).
 * Caja blanca: categoría desactivada por el usuario, mensaje que supera los 500 caracteres,
 * notificación ajena o inexistente.
 */
class NotificacionServiceTest {

	private NotificacionRepository repositorio;
	private PerfilService perfil;
	private PreferenciasNotificacionService preferencias;
	private NotificacionService servicio;

	@BeforeEach
	void preparar() {
		repositorio = mock(NotificacionRepository.class);
		perfil = mock(PerfilService.class);
		preferencias = mock(PreferenciasNotificacionService.class);
		servicio = new NotificacionService(repositorio, perfil);
		ReflectionTestUtils.setField(servicio, "preferencias", preferencias);
		when(repositorio.save(any(Notificacion.class))).thenAnswer(i -> i.getArgument(0));
	}

	private Usuario usuario(Long id) {
		Usuario u = new Usuario();
		ReflectionTestUtils.setField(u, "id", id);
		return u;
	}

	@Test
	void crearGuardaLaNotificacionSiLaCategoriaEstaActivada() {
		when(preferencias.permite(5L, "OBRA_VALIDADA")).thenReturn(true);

		Notificacion n = servicio.crear(5L, 1L, "OBRA_VALIDADA", "Hola");

		assertEquals(5L, n.getUsuarioId());
		assertEquals(1L, n.getObraId());
		assertEquals("Hola", n.getMensaje());
	}

	@Test
	void siElUsuarioDesactivoLaCategoriaNoSeCreaNada() {
		when(preferencias.permite(5L, "OBRA_VALIDADA")).thenReturn(false);

		assertNull(servicio.crear(5L, 1L, "OBRA_VALIDADA", "Hola"));
		verify(repositorio, never()).save(any());
	}

	@Test
	void unMensajeLargoSeRecortaA500CaracteresConPuntosSuspensivos() {
		when(preferencias.permite(5L, "OBRA_RECHAZADA")).thenReturn(true);

		Notificacion n = servicio.crear(5L, 1L, "OBRA_RECHAZADA", "x".repeat(900));

		assertEquals(500, n.getMensaje().length());
		assertTrue(n.getMensaje().endsWith("…"));
	}

	@Test
	void unMensajeDeExactamente500CaracteresNoSeRecorta() {
		when(preferencias.permite(5L, "OBRA_RECHAZADA")).thenReturn(true);

		Notificacion n = servicio.crear(5L, 1L, "OBRA_RECHAZADA", "x".repeat(500));

		assertEquals("x".repeat(500), n.getMensaje());
	}

	@Test
	void misNotificacionesDevuelveLasDelUsuario() {
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L));
		when(repositorio.findTop50ByUsuarioIdOrderByFechaDesc(5L))
				.thenReturn(List.of(new Notificacion(5L, 1L, "T", "m")));

		assertEquals(1, servicio.misNotificaciones("a@a.com").size());
	}

	@Test
	void contarNoLeidasDelegaEnElRepositorio() {
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L));
		when(repositorio.countByUsuarioIdAndLeidaFalse(5L)).thenReturn(3L);

		assertEquals(3L, servicio.contarNoLeidas("a@a.com"));
	}

	@Test
	void marcarLeidaCambiaElEstadoDeLaNotificacion() {
		Notificacion n = new Notificacion(5L, 1L, "T", "m");
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L));
		when(repositorio.findByIdAndUsuarioId(7L, 5L)).thenReturn(Optional.of(n));

		Notificacion r = servicio.marcarLeida("a@a.com", 7L);

		assertTrue(r.isLeida());
		ArgumentCaptor<Notificacion> captor = ArgumentCaptor.forClass(Notificacion.class);
		verify(repositorio).save(captor.capture());
		assertTrue(captor.getValue().isLeida());
	}

	@Test
	void marcarLeidaUnaNotificacionAjenaOInexistenteFalla() {
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L));
		when(repositorio.findByIdAndUsuarioId(7L, 5L)).thenReturn(Optional.empty());

		assertThrows(NoSuchElementException.class, () -> servicio.marcarLeida("a@a.com", 7L));
		verify(repositorio, never()).save(any());
	}

	@Test
	void marcarTodasLeidasDevuelveCuantasCambiaron() {
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario(5L));
		when(repositorio.marcarTodasLeidas(5L)).thenReturn(4);

		assertEquals(4, servicio.marcarTodasLeidas("a@a.com"));
	}
}
