package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.example.demo.entity.GeneroObra;

class GeneroExternoMapperTest {

	private final GeneroExternoMapper mapper = new GeneroExternoMapper();

	@Test
	void debeConvertirGenerosTmdbEnEspanol() {

		assertEquals(Set.of(GeneroObra.ACCION, GeneroObra.AVENTURA),
				mapper.convertirGeneros(List.of("Acción", "Aventura")));
	}

	@Test
	void debeConvertirGenerosTmdbEnIngles() {

		assertEquals(Set.of(GeneroObra.FANTASIA, GeneroObra.TERROR),
				mapper.convertirGeneros(List.of("Fantasy", "Horror")));
	}

	@Test
	void debeConvertirGenerosCombinados() {

		assertEquals(Set.of(GeneroObra.ACCION, GeneroObra.AVENTURA),
				mapper.convertirGeneros(List.of("Action & Adventure")));
	}

	@Test
	void debeConvertirCienciaFiccionYFantasia() {

		assertEquals(Set.of(GeneroObra.CIENCIA_FICCION, GeneroObra.FANTASIA),
				mapper.convertirGeneros(List.of("Sci-Fi & Fantasy")));
	}

	@Test
	void debeConvertirCategoriasGoogleBooks() {

		assertEquals(Set.of(GeneroObra.FANTASIA, GeneroObra.ROMANCE),
				mapper.convertirGeneros(List.of("Fiction / Fantasy / Romance")));
	}

	@Test
	void debeConvertirLiteraturaJuvenil() {

		assertEquals(Set.of(GeneroObra.JUVENIL, GeneroObra.FANTASIA),
				mapper.convertirGeneros(List.of("Young Adult Fiction / Fantasy")));
	}

	@Test
	void debeConvertirGenerosRawg() {

		assertEquals(Set.of(GeneroObra.RPG, GeneroObra.ESTRATEGIA, GeneroObra.SHOOTER),
				mapper.convertirGeneros(List.of("RPG", "Strategy", "Shooter")));
	}

	@Test
	void debeEvitarGenerosDuplicados() {

		assertEquals(Set.of(GeneroObra.ACCION), mapper.convertirGeneros(List.of("Action", "Acción", "ACTION")));
	}

	@Test
	void debeIgnorarGenerosDesconocidos() {

		assertEquals(Set.of(GeneroObra.FANTASIA), mapper.convertirGeneros(List.of("Desconocido", "Fantasy")));
	}

	@Test
	void debeAceptarListaNula() {

		assertTrue(mapper.convertirGeneros(null).isEmpty());
	}

	@Test
	void debeAceptarListaVacia() {

		assertTrue(mapper.convertirGeneros(List.of()).isEmpty());
	}

	@Test
	void debeIgnorarElementosNulosYVacios() {

		assertEquals(Set.of(GeneroObra.DRAMA), mapper.convertirGeneros(Arrays.asList(null, "", "   ", "Drama")));
	}

	@Test
	void debeNormalizarMayusculasTildesYEspacios() {

		assertEquals(Set.of(GeneroObra.CIENCIA_FICCION), mapper.convertirGeneros(List.of("  CIENCIA  FICCIÓN  ")));
	}

	@Test
	void debeConservarFiccionGeneral() {
		assertEquals(Set.of("FICCION"), mapper.convertirGenerosDesconocidos(List.of("Fiction / General")));
	}

	@Test
	void debeConservarFiccionClasica() {
		assertEquals(Set.of("FICCION", "CLASICOS"), mapper.convertirGenerosDesconocidos(List.of("Fiction / Classics")));
	}

	@Test
	void debeConservarComicsYSuperheroes() {
		assertEquals(Set.of("COMICS", "SUPERHEROES"),
				mapper.convertirGenerosDesconocidos(List.of("Comics & Graphic Novels / Superheroes")));
	}

	@Test
	void debeAdmitirGenerosCompletamenteNuevos() {
		assertEquals(Set.of("CYBERPUNK", "DARK_ACADEMIA"),
				mapper.convertirGenerosDesconocidos(List.of("Cyberpunk", "Dark Academia")));
	}

	@Test
	void noDebeDuplicarGenerosDelEnumerado() {
		assertTrue(mapper.convertirGenerosDesconocidos(List.of("Action", "Acción", "Fantasy")).isEmpty());
	}

	@Test
	void debeSepararGenerosConocidosYDesconocidos() {
		List<String> categorias = List.of("Action / Cyberpunk");

		assertEquals(Set.of(GeneroObra.ACCION), mapper.convertirGeneros(categorias));

		assertEquals(Set.of("CYBERPUNK"), mapper.convertirGenerosDesconocidos(categorias));
	}

	@Test
	void debeEvitarDuplicadosExternos() {
		assertEquals(Set.of("CYBERPUNK"),
				mapper.convertirGenerosDesconocidos(List.of("Cyberpunk", "CYBERPUNK", " cyberpunk ")));
	}

	@Test
	void debeUnificarEquivalenciasExternas() {
		assertEquals(Set.of("FICCION"), mapper.convertirGenerosDesconocidos(List.of("Fiction", "Ficción")));
	}

	@Test
	void debeIgnorarCategoriasSinInformacion() {
		assertTrue(mapper.convertirGenerosDesconocidos(List.of("General", "Unknown", "Desconocido")).isEmpty());
	}

	@Test
	void debeAceptarGenerosExternosNulos() {
		assertTrue(mapper.convertirGenerosDesconocidos(null).isEmpty());
	}

	@Test
	void debeIgnorarElementosExternosVacios() {
		assertTrue(mapper.convertirGenerosDesconocidos(Arrays.asList(null, "", "   ")).isEmpty());
	}

	@Test
	void debeRechazarGenerosExcesivamenteLargos() {
		assertTrue(mapper.convertirGenerosDesconocidos(List.of("a".repeat(121))).isEmpty());
	}
}