package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.example.demo.entity.GeneroObra;

/**
 * Pruebas unitarias de TmdbGeneroMapper.
 *
 * Caja negra: cada identificador de género de TMDB debe dar el género equivalente de Shelfie.
 * Caja blanca: cubre cada rama del switch, la lista nula, los nulos dentro de la lista y los
 * identificadores desconocidos.
 */
class TmdbGeneroMapperTest {

	private final TmdbGeneroMapper mapper = new TmdbGeneroMapper();

	@Test
	void unaListaNulaDevuelveUnConjuntoVacio() {
		assertTrue(mapper.convertirGeneros(null).isEmpty());
	}

	@Test
	void unaListaVaciaDevuelveUnConjuntoVacio() {
		assertTrue(mapper.convertirGeneros(List.of()).isEmpty());
	}

	@Test
	void losNulosDentroDeLaListaSeIgnoran() {
		Set<GeneroObra> r = mapper.convertirGeneros(Arrays.asList(null, 28));

		assertEquals(Set.of(GeneroObra.ACCION), r);
	}

	@Test
	void unIdentificadorDesconocidoSeOmite() {
		assertTrue(mapper.convertirGeneros(List.of(999999)).isEmpty());
	}

	@Test
	void convierteLosGenerosDePeliculas() {
		assertEquals(Set.of(GeneroObra.ACCION), mapper.convertirGeneros(List.of(28)));
		assertEquals(Set.of(GeneroObra.AVENTURA), mapper.convertirGeneros(List.of(12)));
		assertEquals(Set.of(GeneroObra.ANIMACION), mapper.convertirGeneros(List.of(16)));
		assertEquals(Set.of(GeneroObra.COMEDIA), mapper.convertirGeneros(List.of(35)));
		assertEquals(Set.of(GeneroObra.CRIMEN), mapper.convertirGeneros(List.of(80)));
		assertEquals(Set.of(GeneroObra.DOCUMENTAL), mapper.convertirGeneros(List.of(99)));
		assertEquals(Set.of(GeneroObra.DRAMA), mapper.convertirGeneros(List.of(18)));
		assertEquals(Set.of(GeneroObra.INFANTIL), mapper.convertirGeneros(List.of(10751)));
		assertEquals(Set.of(GeneroObra.FANTASIA), mapper.convertirGeneros(List.of(14)));
		assertEquals(Set.of(GeneroObra.HISTORICO), mapper.convertirGeneros(List.of(36)));
		assertEquals(Set.of(GeneroObra.TERROR), mapper.convertirGeneros(List.of(27)));
		assertEquals(Set.of(GeneroObra.MUSICAL), mapper.convertirGeneros(List.of(10402)));
		assertEquals(Set.of(GeneroObra.MISTERIO), mapper.convertirGeneros(List.of(9648)));
		assertEquals(Set.of(GeneroObra.ROMANCE), mapper.convertirGeneros(List.of(10749)));
		assertEquals(Set.of(GeneroObra.CIENCIA_FICCION), mapper.convertirGeneros(List.of(878)));
		assertEquals(Set.of(GeneroObra.THRILLER), mapper.convertirGeneros(List.of(53)));
		assertEquals(Set.of(GeneroObra.BELICO), mapper.convertirGeneros(List.of(10752)));
		assertEquals(Set.of(GeneroObra.WESTERN), mapper.convertirGeneros(List.of(37)));
	}

	@Test
	void convierteLosGenerosEspecificosDeSeries() {
		assertEquals(Set.of(GeneroObra.ACCION, GeneroObra.AVENTURA), mapper.convertirGeneros(List.of(10759)));
		assertEquals(Set.of(GeneroObra.INFANTIL), mapper.convertirGeneros(List.of(10762)));
		assertEquals(Set.of(GeneroObra.DOCUMENTAL), mapper.convertirGeneros(List.of(10763)));
		assertEquals(Set.of(GeneroObra.REALITY), mapper.convertirGeneros(List.of(10764)));
		assertEquals(Set.of(GeneroObra.CIENCIA_FICCION), mapper.convertirGeneros(List.of(10765)));
		assertEquals(Set.of(GeneroObra.TELENOVELA), mapper.convertirGeneros(List.of(10766)));
		assertEquals(Set.of(GeneroObra.REALITY), mapper.convertirGeneros(List.of(10767)));
		assertEquals(Set.of(GeneroObra.BELICO), mapper.convertirGeneros(List.of(10768)));
	}

	@Test
	void variosIdentificadoresSinRepetirGeneros() {
		Set<GeneroObra> r = mapper.convertirGeneros(List.of(28, 10759, 10765, 878));

		assertEquals(Set.of(GeneroObra.ACCION, GeneroObra.AVENTURA, GeneroObra.CIENCIA_FICCION), r);
	}
}
