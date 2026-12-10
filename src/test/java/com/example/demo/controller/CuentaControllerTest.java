package com.example.demo.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.example.demo.dto.EliminarCuentaRequest;
import com.example.demo.service.CuentaService;

/**
 * Pruebas de CuentaController (H4.7: eliminar el perfil).
 * Caja negra: al eliminar la cuenta se cierra la sesión y se responde "Cuenta eliminada";
 * con una contraseña incorrecta el error llega al usuario y la sesión no se cierra.
 * Caja blanca: petición con y sin sesión previa, y el manejador de errores.
 */
class CuentaControllerTest {

	private CuentaService servicio;
	private Authentication auth;
	private CuentaController controller;
	private EliminarCuentaRequest peticion;

	@BeforeEach
	void preparar() {
		servicio = mock(CuentaService.class);
		auth = mock(Authentication.class);
		when(auth.getName()).thenReturn("a@a.com");
		controller = new CuentaController(servicio);

		peticion = new EliminarCuentaRequest();
		peticion.setPassword("1234");
	}

	@Test
	void eliminarBorraLaCuentaYCierraLaSesion() {
		MockHttpServletRequest http = new MockHttpServletRequest();
		MockHttpSession sesion = (MockHttpSession) http.getSession(true);

		ResponseEntity<String> r = controller.eliminar(peticion, auth, http);

		verify(servicio).eliminar("a@a.com", "1234");
		assertEquals("Cuenta eliminada", r.getBody());
		assertTrue(sesion.isInvalid());
		assertNull(SecurityContextHolder.getContext().getAuthentication());
	}

	@Test
	void eliminarSinSesionPreviaTambienFunciona() {
		MockHttpServletRequest http = new MockHttpServletRequest();

		ResponseEntity<String> r = controller.eliminar(peticion, auth, http);

		assertEquals("Cuenta eliminada", r.getBody());
	}

	@Test
	void conUnaContrasenaIncorrectaElErrorSePropagaYLaSesionSigueAbierta() {
		MockHttpServletRequest http = new MockHttpServletRequest();
		MockHttpSession sesion = (MockHttpSession) http.getSession(true);
		doThrow(new IllegalArgumentException("Contraseña incorrecta")).when(servicio).eliminar("a@a.com", "1234");

		assertThrows(IllegalArgumentException.class, () -> controller.eliminar(peticion, auth, http));

		assertTrue(!sesion.isInvalid());
	}

	@Test
	void elManejadorDeErroresDevuelveElMensaje() {
		assertEquals("Contraseña incorrecta",
				controller.manejarError(new IllegalArgumentException("Contraseña incorrecta")));
	}
}
