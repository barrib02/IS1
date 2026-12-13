package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.dto.LogroResponse;
import com.example.demo.dto.ModeradorDTO;
import com.example.demo.dto.NivelResponse;
import com.example.demo.service.GestionModeradoresService;
import com.example.demo.service.LogroService;
import com.example.demo.service.NivelService;
import com.example.demo.service.SocialService;

/** Los controladores de nivel, logros y moderadores solo delegan y traducen los errores. */
class NivelLogrosModeradoresControllerTest {

	private Authentication auth;

	@BeforeEach
	void preparar() {
		auth = mock(Authentication.class);
		when(auth.getName()).thenReturn("alba@test.com");
	}

	@Test
	void miNivelUsaElUsuarioDeLaSesion() {
		NivelService servicio = mock(NivelService.class);
		NivelResponse esperado = new NivelResponse(2, 150, 100, 300, 25);
		when(servicio.miNivel("alba@test.com")).thenReturn(esperado);

		assertSame(esperado, new NivelController(servicio).miNivel(auth));
	}

	@Test
	void nivelControllerTraduceElErrorDeDatos() {
		assertEquals("malo", new NivelController(mock(NivelService.class)).manejarError(new IllegalArgumentException("malo")));
	}

	@Test
	void misLogrosUsaElUsuarioDeLaSesion() {
		LogroService servicio = mock(LogroService.class);
		List<LogroResponse> esperado = List.of();
		when(servicio.misLogros("alba@test.com")).thenReturn(esperado);

		assertSame(esperado, new LogroController(servicio).misLogros(auth));
	}

	@Test
	void logroControllerTraduceElErrorDeDatos() {
		assertEquals("malo", new LogroController(mock(LogroService.class)).manejarError(new IllegalArgumentException("malo")));
	}

	@Test
	void elNivelDeOtroUsuarioCompruebaElAccesoPrimero() {
		SocialController controller = new SocialController(mock(SocialService.class), null, null);
		SocialService social = (SocialService) ReflectionTestUtils.getField(controller, "social");
		NivelService nivelService = mock(NivelService.class);
		ReflectionTestUtils.setField(controller, "nivelService", nivelService);
		NivelResponse esperado = new NivelResponse(1, 0, 0, 100, 0);
		when(nivelService.nivelDe(7L)).thenReturn(esperado);

		assertSame(esperado, controller.nivelDe(7L, auth));
		verify(social).comprobarAcceso("alba@test.com", 7L);
	}

	@Test
	void moderadoresDelegaEnElServicio() {
		GestionModeradoresService servicio = mock(GestionModeradoresService.class);
		ModeradorDTO dto = new ModeradorDTO(2L, "Bea", null, "MODERADOR", false);
		when(servicio.listar("alba@test.com")).thenReturn(List.of(dto));
		when(servicio.buscar("alba@test.com", "be")).thenReturn(List.of(dto));
		when(servicio.darRol("alba@test.com", 2L)).thenReturn(dto);
		when(servicio.quitarRol("alba@test.com", 2L)).thenReturn(dto);
		ModeradoresController c = new ModeradoresController(servicio);

		assertEquals(List.of(dto), c.listar(auth));
		assertEquals(List.of(dto), c.buscar("be", auth));
		assertSame(dto, c.dar(2L, auth));
		assertSame(dto, c.quitar(2L, auth));
	}

	@Test
	void moderadoresTraduceLosErrores() {
		ModeradoresController c = new ModeradoresController(mock(GestionModeradoresService.class));

		assertEquals("a", c.datosIncorrectos(new IllegalArgumentException("a")));
		assertEquals("b", c.sinPermisos(new SecurityException("b")));
		assertEquals("c", c.noEncontrado(new NoSuchElementException("c")));
	}
}
