package com.example.demo.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/**
 * Pruebas de caja negra de las validaciones de los formularios (H6.1 registro y H1.6 listas):
 * se comprueba qué datos acepta y cuáles rechaza cada formulario, con valores límite.
 */
class ValidacionDtoTest {

	private static ValidatorFactory fabrica;
	private static Validator validador;

	@BeforeAll
	static void abrir() {
		fabrica = Validation.buildDefaultValidatorFactory();
		validador = fabrica.getValidator();
	}

	@AfterAll
	static void cerrar() {
		fabrica.close();
	}

	private RegistroRequest registro(String nombre, String email, String password) {
		RegistroRequest r = new RegistroRequest();
		r.setNombre(nombre);
		r.setEmail(email);
		r.setPassword(password);
		return r;
	}

	private ListaRequest lista(String nombre) {
		ListaRequest r = new ListaRequest();
		r.setNombre(nombre);
		return r;
	}

	// ---------- Registro ----------

	@Test
	void unRegistroCorrectoNoTieneErrores() {
		assertTrue(validador.validate(registro("Alba", "alba@test.com", "12345678")).isEmpty());
	}

	@Test
	void sinNombreElRegistroSeRechaza() {
		Set<ConstraintViolation<RegistroRequest>> errores = validador
				.validate(registro("  ", "alba@test.com", "12345678"));

		assertEquals(1, errores.size());
		assertEquals("El nombre es obligatorio", errores.iterator().next().getMessage());
	}

	@Test
	void unCorreoSinFormatoValidoSeRechaza() {
		assertEquals(1, validador.validate(registro("Alba", "esto-no-es-un-correo", "12345678")).size());
	}

	@Test
	void sinCorreoElRegistroSeRechaza() {
		assertTrue(validador.validate(registro("Alba", "", "12345678")).size() >= 1);
	}

	@Test
	void unaContrasenaDe7CaracteresSeRechazaYUnaDe8SeAcepta() {
		assertEquals(1, validador.validate(registro("Alba", "alba@test.com", "1234567")).size());
		assertTrue(validador.validate(registro("Alba", "alba@test.com", "12345678")).isEmpty());
	}

	@Test
	void unaContrasenaDe72CaracteresSeAceptaYUnaDe73SeRechaza() {
		assertTrue(validador.validate(registro("Alba", "alba@test.com", "a".repeat(72))).isEmpty());
		assertEquals(1, validador.validate(registro("Alba", "alba@test.com", "a".repeat(73))).size());
	}

	// ---------- Listas ----------

	@Test
	void unaListaConNombreValidoNoTieneErrores() {
		assertTrue(validador.validate(lista("Favoritas")).isEmpty());
	}

	@Test
	void unaListaSinNombreSeRechaza() {
		assertEquals(1, validador.validate(lista("   ")).size());
	}

	@Test
	void unNombreDeListaDe100CaracteresSeAceptaYUnoDe101SeRechaza() {
		assertTrue(validador.validate(lista("a".repeat(100))).isEmpty());
		assertEquals(1, validador.validate(lista("a".repeat(101))).size());
	}
}
