package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailSendException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegistroRequest;
import com.example.demo.service.UsuarioService;

/**
 * Pruebas de AuthController (H6.1 registro y verificación, H6.2 inicio y cierre de sesión).
 *
 * Caja negra: registro correcto (201), correo repetido (409), verificación con enlace válido
 * o caducado, login correcto o incorrecto y cierre de sesión.
 * Caja blanca: fallo al enviar el correo (500), login con y sin sesión previa, logout con y
 * sin sesión.
 */
class AuthControllerTest {

	private UsuarioService usuarioService;
	private SecurityContextRepository repositorioContexto;
	private AuthController controller;

	@BeforeEach
	void preparar() {
		usuarioService = mock(UsuarioService.class);
		repositorioContexto = mock(SecurityContextRepository.class);
		controller = new AuthController(usuarioService, repositorioContexto);
	}

	@AfterEach
	void limpiar() {
		SecurityContextHolder.clearContext();
	}

	private RegistroRequest registro() {
		RegistroRequest r = new RegistroRequest();
		r.setNombre("Alba");
		r.setEmail("alba@test.com");
		r.setPassword("12345678");
		return r;
	}

	private LoginRequest login(String password) {
		LoginRequest r = new LoginRequest();
		r.setEmail("alba@test.com");
		r.setPassword(password);
		return r;
	}

	// ---------- Registro ----------

	@Test
	void unRegistroCorrectoDevuelve201() {
		ResponseEntity<String> r = controller.registrar(registro());

		assertEquals(HttpStatus.CREATED, r.getStatusCode());
		verify(usuarioService).registrar("Alba", "alba@test.com", "12345678");
	}

	@Test
	void unCorreoYaRegistradoDevuelve409ConElMensaje() {
		doThrow(new IllegalArgumentException("El correo ya está registrado")).when(usuarioService)
				.registrar("Alba", "alba@test.com", "12345678");

		ResponseEntity<String> r = controller.registrar(registro());

		assertEquals(HttpStatus.CONFLICT, r.getStatusCode());
		assertEquals("El correo ya está registrado", r.getBody());
	}

	@Test
	void siFallaElEnvioDelCorreoDevuelve500YDiceQueLaCuentaNoSeHaCreado() {
		doThrow(new MailSendException("sin conexión")).when(usuarioService).registrar("Alba", "alba@test.com",
				"12345678");

		ResponseEntity<String> r = controller.registrar(registro());

		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, r.getStatusCode());
		assertTrue(r.getBody().contains("La cuenta no ha sido creada"));
	}

	// ---------- Verificación ----------

	@Test
	void unEnlaceDeVerificacionValidoDevuelve200() {
		when(usuarioService.verificarEmail("abc")).thenReturn(true);

		assertEquals(HttpStatus.OK, controller.verificarEmail("abc").getStatusCode());
	}

	@Test
	void unEnlaceDeVerificacionCaducadoDevuelve400() {
		when(usuarioService.verificarEmail("abc")).thenReturn(false);

		assertEquals(HttpStatus.BAD_REQUEST, controller.verificarEmail("abc").getStatusCode());
	}

	// ---------- Inicio de sesión ----------

	@Test
	void unLoginIncorrectoDevuelve401YNoGuardaLaSesion() {
		when(usuarioService.login("alba@test.com", "mala")).thenReturn(false);

		ResponseEntity<String> r = controller.login(login("mala"), new MockHttpServletRequest(),
				new MockHttpServletResponse());

		assertEquals(HttpStatus.UNAUTHORIZED, r.getStatusCode());
		verify(repositorioContexto, never()).saveContext(any(), any(), any());
		assertNull(SecurityContextHolder.getContext().getAuthentication());
	}

	@Test
	void unLoginCorrectoGuardaLaAutenticacionEnLaSesion() {
		when(usuarioService.login("alba@test.com", "12345678")).thenReturn(true);
		MockHttpServletRequest http = new MockHttpServletRequest();

		ResponseEntity<String> r = controller.login(login("12345678"), http, new MockHttpServletResponse());

		assertEquals(HttpStatus.OK, r.getStatusCode());
		assertEquals("alba@test.com", SecurityContextHolder.getContext().getAuthentication().getName());
		verify(repositorioContexto).saveContext(any(), any(), any());
	}

	@Test
	void conRecordarmeLaSesionDura30DiasYLaCookieEsPersistente() {
		when(usuarioService.login("alba@test.com", "12345678")).thenReturn(true);
		MockHttpServletRequest http = new MockHttpServletRequest();
		MockHttpServletResponse respuesta = new MockHttpServletResponse();
		LoginRequest peticion = login("12345678");
		peticion.setRecordar(true);

		controller.login(peticion, http, respuesta);

		assertEquals(30 * 24 * 60 * 60, http.getSession().getMaxInactiveInterval());
		String cookie = respuesta.getHeader("Set-Cookie");
		assertNotNull(cookie);
		assertTrue(cookie.contains("JSESSIONID="));
		assertTrue(cookie.contains("Max-Age=" + 30 * 24 * 60 * 60));
		assertTrue(cookie.contains("HttpOnly"));
	}

	@Test
	void sinRecordarmeNoSeCreaUnaCookiePersistente() {
		when(usuarioService.login("alba@test.com", "12345678")).thenReturn(true);
		MockHttpServletResponse respuesta = new MockHttpServletResponse();

		controller.login(login("12345678"), new MockHttpServletRequest(), respuesta);

		assertNull(respuesta.getHeader("Set-Cookie"));
	}

	@Test
	void unLoginCorrectoConSesionPreviaRenuevaElIdentificadorDeSesion() {
		when(usuarioService.login("alba@test.com", "12345678")).thenReturn(true);
		MockHttpServletRequest http = new MockHttpServletRequest();
		MockHttpSession sesion = (MockHttpSession) http.getSession(true);
		String antes = sesion.getId();

		controller.login(login("12345678"), http, new MockHttpServletResponse());

		assertTrue(!antes.equals(http.getSession(false).getId()));
	}

	// ---------- Cierre de sesión ----------

	@Test
	void cerrarSesionInvalidaLaSesionYLimpiaLaAutenticacion() {
		MockHttpServletRequest http = new MockHttpServletRequest();
		MockHttpSession sesion = (MockHttpSession) http.getSession(true);

		ResponseEntity<String> r = controller.logout(http);

		assertEquals(HttpStatus.OK, r.getStatusCode());
		assertTrue(sesion.isInvalid());
		assertNull(SecurityContextHolder.getContext().getAuthentication());
	}

	@Test
	void cerrarSesionSinSesionPreviaTambienDevuelve200() {
		assertEquals(HttpStatus.OK, controller.logout(new MockHttpServletRequest()).getStatusCode());
	}
}
