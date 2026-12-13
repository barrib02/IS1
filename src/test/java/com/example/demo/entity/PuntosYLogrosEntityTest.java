package com.example.demo.entity;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PuntosYLogrosEntityTest {

	@Test
	void puntosUsuarioGuardaSusDatos() {
		PuntosUsuario p = new PuntosUsuario(3L, "RESENA:9", 15);

		assertEquals(3L, p.getUsuarioId());
		assertEquals("RESENA:9", p.getClave());
		assertEquals(15, p.getPuntos());
		assertNotNull(p.getFecha());
		assertNull(p.getId());
	}

	@Test
	void logroUsuarioGuardaSusDatos() {
		LogroUsuario l = new LogroUsuario(3L, TipoLogro.VETERANO);

		assertEquals(3L, l.getUsuarioId());
		assertEquals(TipoLogro.VETERANO, l.getLogro());
		assertNotNull(l.getFecha());
		assertNull(l.getId());
	}

	@Test
	void losConstructoresVaciosExistenParaJpa() {
		assertNull(new PuntosUsuario().getClave());
		assertNull(new LogroUsuario().getLogro());
	}

	@Test
	void cadaAccionTieneDescripcion() {
		for (AccionPuntos a : AccionPuntos.values()) {
			assertFalse(a.getDescripcion().isBlank(), a.name());
			assertTrue(a.getPuntos() > 0, a.name());
		}
	}

	@Test
	void losLogrosDefinenSusMetas() {
		assertEquals(TipoLogro.Metrica.NIVEL, TipoLogro.VETERANO.getMetrica());
		assertEquals(5, TipoLogro.VETERANO.getMeta());
		assertEquals(10, TipoLogro.LEYENDA.getMeta());
		assertEquals(TipoInsignia.values().length, TipoLogro.COMPLETISTA.getMeta());
	}

	@Test
	void losLogrosNoMidenLoMismoQueLasInsignias() {
		// Las insignias cuentan cantidades pequeñas de acciones; los logros miden otras cosas.
		java.util.Set<String> deInsignias = java.util.Arrays.stream(TipoInsignia.Metrica.values())
				.map(Enum::name).collect(java.util.stream.Collectors.toSet());
		for (TipoLogro l : TipoLogro.values()) {
			String metrica = l.getMetrica().name();
			if (!metrica.equals("INSIGNIAS")) {
				assertFalse(deInsignias.contains(metrica), l.name() + " repite la métrica " + metrica);
			}
		}
	}
}
