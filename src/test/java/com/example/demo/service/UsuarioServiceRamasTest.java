package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.example.demo.entity.Usuario;
import com.example.demo.repository.UsuarioRepository;

/**
 * Pruebas complementarias de UsuarioService (H6.1 registro y verificación, H6.2 login).
 *
 * Caja negra: contraseñas inválidas (corta, nula, en blanco, demasiado larga), tokens de
 * verificación válidos, desconocidos, vacíos y caducados, y los distintos fallos de login.
 * Caja blanca: valores límite (7 y 8 caracteres; 72 bytes), token sin fecha de caducidad,
 * cuenta sin verificar y contraseña incorrecta.
 */
class UsuarioServiceRamasTest {

	private UsuarioRepository repo;
	private BCryptPasswordEncoder encoder;
	private EmailService correo;
	private UsuarioService servicio;

	@BeforeEach
	void preparar() {
		repo = mock(UsuarioRepository.class);
		encoder = mock(BCryptPasswordEncoder.class);
		correo = mock(EmailService.class);
		servicio = new UsuarioService(repo, encoder, correo);
		when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
	}

	private Usuario usuarioVerificable(String token, LocalDateTime expira) {
		Usuario u = new Usuario("Ana", "ana@a.com", "hash");
		u.setTokenVerificacion(token);
		u.setTokenExpiracion(expira);
		return u;
	}

	// ---------- Registro ----------

	@Test
	void unaContrasenaNulaEnBlancoOCortaSeRechaza() {
		assertThrows(IllegalArgumentException.class, () -> servicio.registrar("Ana", "a@a.com", null));
		assertThrows(IllegalArgumentException.class, () -> servicio.registrar("Ana", "a@a.com", "        "));
		assertThrows(IllegalArgumentException.class, () -> servicio.registrar("Ana", "a@a.com", "1234567"));
		verify(repo, never()).save(any());
	}

	@Test
	void unNombreDeUsuarioOcupadoSeRechaza() {
		when(repo.existsByEmail("a@a.com")).thenReturn(false);
		when(repo.existsByNombreIgnoreCase("Ana")).thenReturn(true);

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> servicio.registrar(" Ana ", "a@a.com", "12345678"));

		assertEquals("El nombre de usuario no está disponible", e.getMessage());
		verify(repo, never()).save(any());
	}

	@Test
	void unaContrasenaDeOchoCaracteresSeAcepta() {
		when(repo.existsByEmail("a@a.com")).thenReturn(false);
		when(encoder.encode("12345678")).thenReturn("hash");

		Usuario u = servicio.registrar("Ana", "a@a.com", "12345678");

		assertEquals("hash", u.getPassword());
	}

	@Test
	void unaContrasenaDeMasDe72BytesSeRechaza() {
		String larga = "a".repeat(73);

		assertThrows(IllegalArgumentException.class, () -> servicio.registrar("Ana", "a@a.com", larga));
	}

	@Test
	void el72BytesExactosEsElLimiteAceptado() {
		when(encoder.encode(any())).thenReturn("hash");

		assertNotNull(servicio.registrar("Ana", "a@a.com", "a".repeat(72)));
	}

	@Test
	void ElLimiteSeMideEnBytesYNoEnCaracteres() {
		// 40 letras "ñ" son 40 caracteres pero 80 bytes en UTF-8.
		assertThrows(IllegalArgumentException.class, () -> servicio.registrar("Ana", "a@a.com", "ñ".repeat(40)));
	}

	@Test
	void elRegistroGuardaLaCuentaSinVerificarConTokenDe24Horas() {
		when(encoder.encode("12345678")).thenReturn("hash");

		Usuario u = servicio.registrar("Ana", "a@a.com", "12345678");

		assertFalse(u.isEmailVerificado());
		assertNotNull(u.getTokenVerificacion());
		assertTrue(u.getTokenExpiracion().isAfter(LocalDateTime.now().plusHours(23)));
		verify(correo).enviarCorreoVerificacion("a@a.com", u.getTokenVerificacion());
	}

	// ---------- Verificación del correo ----------

	@Test
	void unTokenNuloOVacioNoVerifica() {
		assertFalse(servicio.verificarEmail(null));
		assertFalse(servicio.verificarEmail("   "));
		verify(repo, never()).findByTokenVerificacion(any());
	}

	@Test
	void unTokenDesconocidoNoVerifica() {
		when(repo.findByTokenVerificacion("x")).thenReturn(Optional.empty());

		assertFalse(servicio.verificarEmail("x"));
	}

	@Test
	void unTokenSinFechaDeCaducidadNoVerifica() {
		when(repo.findByTokenVerificacion("x")).thenReturn(Optional.of(usuarioVerificable("x", null)));

		assertFalse(servicio.verificarEmail("x"));
		verify(repo, never()).save(any());
	}

	@Test
	void unTokenCaducadoNoVerifica() {
		Usuario u = usuarioVerificable("x", LocalDateTime.now().minusMinutes(1));
		when(repo.findByTokenVerificacion("x")).thenReturn(Optional.of(u));

		assertFalse(servicio.verificarEmail("x"));
		assertFalse(u.isEmailVerificado());
	}

	@Test
	void unTokenVigenteVerificaLaCuentaYSeGastaAlUsarse() {
		Usuario u = usuarioVerificable("x", LocalDateTime.now().plusHours(1));
		when(repo.findByTokenVerificacion("x")).thenReturn(Optional.of(u));

		assertTrue(servicio.verificarEmail("x"));
		assertTrue(u.isEmailVerificado());
		assertNull(u.getTokenVerificacion());
		assertNull(u.getTokenExpiracion());
		verify(repo).save(u);
	}

	// ---------- Login ----------

	@Test
	void loginConCorreoDesconocidoFalla() {
		when(repo.findByEmail("x@a.com")).thenReturn(Optional.empty());

		assertFalse(servicio.login("x@a.com", "12345678"));
	}

	@Test
	void loginConCuentaSinVerificarFalla() {
		Usuario u = new Usuario("Ana", "ana@a.com", "hash");
		u.setEmailVerificado(false);
		when(repo.findByEmail("ana@a.com")).thenReturn(Optional.of(u));
		when(encoder.matches("12345678", "hash")).thenReturn(true);

		assertFalse(servicio.login("ana@a.com", "12345678"));
	}

	@Test
	void loginConContrasenaIncorrectaFalla() {
		Usuario u = new Usuario("Ana", "ana@a.com", "hash");
		u.setEmailVerificado(true);
		when(repo.findByEmail("ana@a.com")).thenReturn(Optional.of(u));
		when(encoder.matches("mala", "hash")).thenReturn(false);

		assertFalse(servicio.login("ana@a.com", "mala"));
	}

	@Test
	void loginConCuentaVerificadaYContrasenaCorrectaFunciona() {
		Usuario u = new Usuario("Ana", "ana@a.com", "hash");
		u.setEmailVerificado(true);
		when(repo.findByEmail("ana@a.com")).thenReturn(Optional.of(u));
		when(encoder.matches("12345678", "hash")).thenReturn(true);

		assertTrue(servicio.login("ana@a.com", "12345678"));
	}
}
