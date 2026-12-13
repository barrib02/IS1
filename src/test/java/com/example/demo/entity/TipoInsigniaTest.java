package com.example.demo.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class TipoInsigniaTest {

	@Test
	void existenAlMenosDiezInsignias() {
		assertTrue(TipoInsignia.values().length >= 10);
	}

	@Test
	void todasTienenDatosCompletosYMetaPositiva() {
		for (TipoInsignia t : TipoInsignia.values()) {
			assertTrue(!t.getNombre().isBlank());
			assertTrue(!t.getDescripcion().isBlank());
			assertTrue(!t.getIcono().isBlank());
			assertTrue(t.getMeta() > 0);
		}
	}

	@Test
	void losNombresNoSeRepiten() {
		long distintos = Arrays.stream(TipoInsignia.values()).map(TipoInsignia::getNombre)
				.collect(Collectors.toSet()).size();
		assertEquals(TipoInsignia.values().length, distintos);
	}

	@Test
	void lasInsigniasPremianPrimerosPasosConMetasPequenas() {
		for (TipoInsignia t : TipoInsignia.values()) {
			assertTrue(t.getMeta() <= 5, t.name() + " pide demasiado para ser una insignia");
		}
	}
}
