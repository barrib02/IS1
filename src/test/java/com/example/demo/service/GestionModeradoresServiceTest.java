package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.dto.ModeradorDTO;
import com.example.demo.entity.RolUsuario;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.UsuarioRepository;

/**
 * Pruebas de GestionModeradoresService (H8.1).
 * Caja negra: solo un moderador puede nombrar o quitar moderadores; no puede quitarse a sí mismo.
 * Caja blanca: búsqueda corta, usuario inexistente, rol nulo.
 */
class GestionModeradoresServiceTest {

	private UsuarioRepository usuarios;
	private PerfilService perfilService;
	private GestionModeradoresService service;
	private Usuario yo;
	private Usuario otro;

	private Usuario usuario(Long id, String nombre, RolUsuario rol) {
		Usuario u = new Usuario();
		ReflectionTestUtils.setField(u, "id", id);
		u.setNombre(nombre);
		u.setRol(rol);
		return u;
	}

	@BeforeEach
	void preparar() {
		usuarios = mock(UsuarioRepository.class);
		perfilService = mock(PerfilService.class);
		service = new GestionModeradoresService(usuarios, perfilService);

		yo = usuario(1L, "Alba", RolUsuario.MODERADOR);
		otro = usuario(2L, "Beatriz", RolUsuario.USUARIO);

		when(perfilService.esModerador("alba@test.com")).thenReturn(true);
		when(perfilService.obtenerUsuarioPorEmail("alba@test.com")).thenReturn(yo);
		when(usuarios.findById(2L)).thenReturn(Optional.of(otro));
		when(usuarios.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
	}

	@Test
	void unUsuarioNormalNoPuedeListar() {
		when(perfilService.esModerador("x@test.com")).thenReturn(false);

		assertThrows(SecurityException.class, () -> service.listar("x@test.com"));
		assertThrows(SecurityException.class, () -> service.buscar("x@test.com", "ab"));
		assertThrows(SecurityException.class, () -> service.darRol("x@test.com", 2L));
		assertThrows(SecurityException.class, () -> service.quitarRol("x@test.com", 2L));
		verify(usuarios, never()).save(any());
	}

	@Test
	void listarDevuelveLosModeradoresMarcandoAlSolicitante() {
		when(usuarios.findByRolOrderByNombreAsc(RolUsuario.MODERADOR)).thenReturn(List.of(yo));

		List<ModeradorDTO> lista = service.listar("alba@test.com");

		assertEquals(1, lista.size());
		assertEquals("Alba", lista.get(0).nombre());
		assertEquals("MODERADOR", lista.get(0).rol());
		assertTrue(lista.get(0).esYo());
	}

	@Test
	void buscarConMenosDeDosLetrasNoConsultaLaBaseDeDatos() {
		assertTrue(service.buscar("alba@test.com", "a").isEmpty());
		assertTrue(service.buscar("alba@test.com", "  b ").isEmpty());
		assertTrue(service.buscar("alba@test.com", null).isEmpty());
		verify(usuarios, never()).buscarParaModeracion(anyString(), any(Pageable.class));
	}

	@Test
	void buscarLimpiaElTextoYDevuelveLosResultados() {
		when(usuarios.buscarParaModeracion(eq("bea"), any(Pageable.class))).thenReturn(List.of(otro));

		List<ModeradorDTO> lista = service.buscar("alba@test.com", "  bea ");

		assertEquals(1, lista.size());
		assertEquals("USUARIO", lista.get(0).rol());
		assertFalse(lista.get(0).esYo());
	}

	@Test
	void darRolConvierteAlUsuarioEnModerador() {
		ModeradorDTO dto = service.darRol("alba@test.com", 2L);

		assertEquals(RolUsuario.MODERADOR, otro.getRol());
		assertEquals("MODERADOR", dto.rol());
		verify(usuarios).save(otro);
	}

	@Test
	void quitarRolDevuelveAlUsuarioAlRolNormal() {
		otro.setRol(RolUsuario.MODERADOR);

		ModeradorDTO dto = service.quitarRol("alba@test.com", 2L);

		assertEquals(RolUsuario.USUARIO, otro.getRol());
		assertEquals("USUARIO", dto.rol());
	}

	@Test
	void nadiePuedeQuitarseASiMismoElRol() {
		assertThrows(IllegalArgumentException.class, () -> service.quitarRol("alba@test.com", 1L));

		assertEquals(RolUsuario.MODERADOR, yo.getRol());
		verify(usuarios, never()).save(any());
	}

	@Test
	void unUsuarioInexistenteDaNoEncontrado() {
		when(usuarios.findById(99L)).thenReturn(Optional.empty());

		assertThrows(NoSuchElementException.class, () -> service.darRol("alba@test.com", 99L));
		assertThrows(NoSuchElementException.class, () -> service.quitarRol("alba@test.com", 99L));
	}

	@Test
	void unUsuarioSinRolSeMuestraComoUsuario() {
		otro.setRol(null);
		when(usuarios.buscarParaModeracion(eq("bea"), any(Pageable.class))).thenReturn(List.of(otro));

		assertEquals("USUARIO", service.buscar("alba@test.com", "bea").get(0).rol());
	}
}
