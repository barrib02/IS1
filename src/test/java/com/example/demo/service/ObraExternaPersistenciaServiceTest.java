
package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import com.example.demo.entity.EstadoValidacion;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;
import com.example.demo.repository.ObraRepository;

import java.util.Optional;
import java.util.Set;

import com.example.demo.entity.GeneroObra;

@ExtendWith(MockitoExtension.class)
class ObraExternaPersistenciaServiceTest {

	// Simulamos el repositorio para no conectarnos a Neon.
	@Mock
	private ObraRepository obraRepository;

	// Creamos el servicio con el repositorio simulado.
	@InjectMocks
	private ObraExternaPersistenciaService persistenciaService;

	@Test
	void debeGuardarReferenciaMinima() {

		// Simulamos que Neon devuelve la obra guardada.
		when(obraRepository.saveAndFlush(any(Obra.class))).thenAnswer(invocacion -> {
			Obra obra = invocacion.getArgument(0);
			obra.setId(100L);
			return obra;
		});

		// Ejecutamos el método de persistencia.
		Obra resultado = persistenciaService.guardarReferencia("TMDB", "671", TipoObra.PELICULA,
				"Harry Potter y la piedra filosofal");

		// Capturamos la obra enviada al repositorio.
		ArgumentCaptor<Obra> captor = ArgumentCaptor.forClass(Obra.class);

		verify(obraRepository, times(1)).saveAndFlush(captor.capture());

		Obra obraGuardada = captor.getValue();

		// Comprobamos su identificación externa.
		assertEquals("TMDB", obraGuardada.getFuenteApi());
		assertEquals("671", obraGuardada.getIdExterno());
		assertEquals(TipoObra.PELICULA, obraGuardada.getTipo());

		// Comprobamos que conserva un título de respaldo.
		assertEquals("Harry Potter y la piedra filosofal", obraGuardada.getTitulo());

		// No almacenamos metadatos que vendrán de la API.
		assertNull(obraGuardada.getDescripcion());
		assertNull(obraGuardada.getImagenUrl());

		// Las obras de APIs no pasan por moderación manual.
		assertTrue(obraGuardada.isValidada());
		assertEquals(EstadoValidacion.VALIDADA, obraGuardada.getEstadoValidacion());

		// El resultado corresponde a la obra guardada.
		assertEquals(100L, resultado.getId());
	}

	@Test
	void debeGuardarIdiomaEspanol() {

		when(obraRepository.saveAndFlush(any(Obra.class))).thenAnswer(i -> i.getArgument(0));

		Obra resultado = persistenciaService.guardarReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro de prueba",
				"es");

		assertEquals("es", resultado.getIdioma());

		verify(obraRepository).saveAndFlush(resultado);
	}

	@Test
	void debeGuardarIdiomaIngles() {

		when(obraRepository.saveAndFlush(any(Obra.class))).thenAnswer(i -> i.getArgument(0));

		Obra resultado = persistenciaService.guardarReferencia("TMDB", "671", TipoObra.PELICULA, "Harry Potter", "en");

		assertEquals("en", resultado.getIdioma());
	}

	@Test
	void debeNormalizarIdioma() {

		when(obraRepository.saveAndFlush(any(Obra.class))).thenAnswer(i -> i.getArgument(0));

		Obra resultado = persistenciaService.guardarReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro de prueba",
				" ES ");

		assertEquals("es", resultado.getIdioma());
	}

	@Test
	void debePermitirIdiomaNulo() {

		when(obraRepository.saveAndFlush(any(Obra.class))).thenAnswer(i -> i.getArgument(0));

		Obra resultado = persistenciaService.guardarReferencia("RAWG", "123", TipoObra.VIDEOJUEGO,
				"Videojuego de prueba", null);

		assertNull(resultado.getIdioma());
	}

	@Test
	void debeIgnorarIdiomaVacio() {

		when(obraRepository.saveAndFlush(any(Obra.class))).thenAnswer(i -> i.getArgument(0));

		Obra resultado = persistenciaService.guardarReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro de prueba",
				"");

		assertNull(resultado.getIdioma());
	}

	@Test
	void debeIgnorarIdiomaConEspacios() {

		when(obraRepository.saveAndFlush(any(Obra.class))).thenAnswer(i -> i.getArgument(0));

		Obra resultado = persistenciaService.guardarReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro de prueba",
				"   ");

		assertNull(resultado.getIdioma());
	}

	@Test
	void debeIgnorarFormatoIdiomaIncorrecto() {

		when(obraRepository.saveAndFlush(any(Obra.class))).thenAnswer(i -> i.getArgument(0));

		Obra resultado = persistenciaService.guardarReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro de prueba",
				"12345");

		assertNull(resultado.getIdioma());
	}

	@Test
	void debeGuardarGenerosConocidos() {

		when(obraRepository.saveAndFlush(any(Obra.class))).thenAnswer(i -> i.getArgument(0));

		Obra resultado = persistenciaService.guardarReferencia("TMDB", "671", TipoObra.PELICULA, "Harry Potter", "en",
				Set.of(GeneroObra.FANTASIA, GeneroObra.AVENTURA));

		assertEquals(Set.of(GeneroObra.FANTASIA, GeneroObra.AVENTURA), resultado.getGeneros());

		assertTrue(resultado.getGenerosExternos().isEmpty());

		verify(obraRepository).saveAndFlush(resultado);
	}

	@Test
	void debeGuardarGenerosDinamicos() {

		when(obraRepository.saveAndFlush(any(Obra.class))).thenAnswer(i -> i.getArgument(0));

		Obra resultado = persistenciaService.guardarReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro de prueba",
				"es", Set.of(), Set.of("FICCION", "CLASICOS"));

		assertEquals(Set.of("FICCION", "CLASICOS"), resultado.getGenerosExternos());

		assertTrue(resultado.getGeneros().isEmpty());
		assertEquals("es", resultado.getIdioma());

		verify(obraRepository).saveAndFlush(resultado);
	}

	@Test
	void debeGuardarAmbosTiposDeGeneros() {

		when(obraRepository.saveAndFlush(any(Obra.class))).thenAnswer(i -> i.getArgument(0));

		Obra resultado = persistenciaService.guardarReferencia("GOOGLE_BOOKS", "123", TipoObra.LIBRO, "Libro de prueba",
				"en", Set.of(GeneroObra.FANTASIA), Set.of("FICCION", "DARK_ACADEMIA"));

		assertEquals(Set.of(GeneroObra.FANTASIA), resultado.getGeneros());

		assertEquals(Set.of("FICCION", "DARK_ACADEMIA"), resultado.getGenerosExternos());
	}

	@Test
	void debeCompletarMetadatosDeReferenciaAntigua() {

		Obra obra = new Obra();
		obra.setId(131L);
		obra.setTitulo("Libro existente");

		when(obraRepository.findById(131L)).thenReturn(Optional.of(obra));

		when(obraRepository.saveAndFlush(obra)).thenReturn(obra);

		Obra resultado = persistenciaService.completarMetadatos(131L, " ES ", Set.of(GeneroObra.MISTERIO),
				Set.of("FICCION", "CLASICOS"));

		assertEquals(131L, resultado.getId());
		assertEquals("Libro existente", resultado.getTitulo());
		assertEquals("es", resultado.getIdioma());

		assertEquals(Set.of(GeneroObra.MISTERIO), resultado.getGeneros());

		assertEquals(Set.of("FICCION", "CLASICOS"), resultado.getGenerosExternos());

		verify(obraRepository).saveAndFlush(obra);
	}

	@Test
	void debeConservarMetadatosAnterioresAlActualizar() {

		Obra obra = new Obra();
		obra.setId(131L);
		obra.setIdioma("es");

		obra.getGeneros().add(GeneroObra.MISTERIO);
		obra.getGenerosExternos().add("FICCION");

		when(obraRepository.findById(131L)).thenReturn(Optional.of(obra));

		when(obraRepository.saveAndFlush(obra)).thenReturn(obra);

		Obra resultado = persistenciaService.completarMetadatos(131L, "en", Set.of(GeneroObra.THRILLER),
				Set.of("CLASICOS"));

		assertEquals("es", resultado.getIdioma());

		assertEquals(Set.of(GeneroObra.MISTERIO, GeneroObra.THRILLER), resultado.getGeneros());

		assertEquals(Set.of("FICCION", "CLASICOS"), resultado.getGenerosExternos());

		verify(obraRepository).saveAndFlush(obra);
	}

	@Test
	void noDebeDuplicarGenerosNiGuardarSiNoHayCambios() {

		Obra obra = new Obra();
		obra.setId(131L);
		obra.setIdioma("es");

		obra.getGeneros().add(GeneroObra.MISTERIO);
		obra.getGenerosExternos().add("FICCION");

		when(obraRepository.findById(131L)).thenReturn(Optional.of(obra));

		Obra resultado = persistenciaService.completarMetadatos(131L, "es", Set.of(GeneroObra.MISTERIO),
				Set.of("FICCION"));

		assertEquals(1, resultado.getGeneros().size());
		assertEquals(1, resultado.getGenerosExternos().size());

		verify(obraRepository, never()).saveAndFlush(any(Obra.class));
	}

	@Test
	void debeRechazarActualizacionDeReferenciaInexistente() {

		when(obraRepository.findById(999L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> persistenciaService.completarMetadatos(999L, "es",
				Set.of(GeneroObra.FANTASIA), Set.of("FICCION")));

		verify(obraRepository, never()).saveAndFlush(any(Obra.class));
	}
}
