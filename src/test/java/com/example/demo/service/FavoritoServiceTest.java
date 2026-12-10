package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.demo.dto.FavoritoResponse;
import com.example.demo.entity.Favorito;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.FavoritoRepository;
import com.example.demo.repository.ObraRepository;

/**
 * Pruebas unitarias de FavoritoService (H4.1: obras favoritas del perfil).
 *
 * Caja negra: máximo de cinco favoritos por categoría, no repetir una obra, quitar,
 * sustituir y reordenar (criterios de aceptación de la historia).
 * Caja blanca: ramas de cada método (obra sin tipo, obra de otro tipo, lista de
 * reordenación con repetidos o incompleta...).
 */
class FavoritoServiceTest {

	private FavoritoRepository favoritoRepository;
	private ObraRepository obraRepository;
	private PerfilService perfilService;

	private FavoritoService service;

	@BeforeEach
	void preparar() {
		favoritoRepository = mock(FavoritoRepository.class);
		obraRepository = mock(ObraRepository.class);
		perfilService = mock(PerfilService.class);

		service = new FavoritoService(favoritoRepository, obraRepository, perfilService);

		Usuario yo = mock(Usuario.class);
		when(yo.getId()).thenReturn(1L);
		when(perfilService.obtenerUsuarioPorEmail("a@a.com")).thenReturn(yo);
	}

	private Obra obra(Long id, String titulo, TipoObra tipo) {
		Obra o = new Obra();
		o.setId(id);
		o.setTitulo(titulo);
		o.setTipo(tipo);
		return o;
	}

	// ---------- Añadir ----------

	@Test
	void anadirLaPrimeraObraLeAsignaLaPosicionUno() {
		Obra dune = obra(5L, "Dune", TipoObra.LIBRO);
		when(obraRepository.findById(5L)).thenReturn(Optional.of(dune));
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L)).thenReturn(Optional.empty());
		when(favoritoRepository.countByUsuarioIdAndTipo(1L, TipoObra.LIBRO)).thenReturn(0L);
		when(favoritoRepository.save(any(Favorito.class))).thenAnswer(inv -> inv.getArgument(0));
		when(obraRepository.findAllById(any())).thenReturn(List.of(dune));

		FavoritoResponse r = service.anadir("a@a.com", 5L);

		assertEquals("Dune", r.getTitulo());
		assertEquals(1, r.getPosicion());
		assertEquals("LIBRO", r.getTipo());
	}

	@Test
	void anadirConDosFavoritosPreviosLeAsignaLaPosicionTres() {
		Obra dune = obra(5L, "Dune", TipoObra.LIBRO);
		when(obraRepository.findById(5L)).thenReturn(Optional.of(dune));
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L)).thenReturn(Optional.empty());
		when(favoritoRepository.countByUsuarioIdAndTipo(1L, TipoObra.LIBRO)).thenReturn(2L);
		when(favoritoRepository.save(any(Favorito.class))).thenAnswer(inv -> inv.getArgument(0));
		when(obraRepository.findAllById(any())).thenReturn(List.of(dune));

		assertEquals(3, service.anadir("a@a.com", 5L).getPosicion());
	}

	@Test
	void anadirConCincoFavoritosEnLaCategoriaLanzaError() {
		when(obraRepository.findById(5L)).thenReturn(Optional.of(obra(5L, "Dune", TipoObra.LIBRO)));
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L)).thenReturn(Optional.empty());
		when(favoritoRepository.countByUsuarioIdAndTipo(1L, TipoObra.LIBRO)).thenReturn(5L);

		assertThrows(IllegalArgumentException.class, () -> service.anadir("a@a.com", 5L));
		verify(favoritoRepository, never()).save(any());
	}

	@Test
	void anadirConCuatroFavoritosEsValido() {
		Obra dune = obra(5L, "Dune", TipoObra.LIBRO);
		when(obraRepository.findById(5L)).thenReturn(Optional.of(dune));
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L)).thenReturn(Optional.empty());
		when(favoritoRepository.countByUsuarioIdAndTipo(1L, TipoObra.LIBRO)).thenReturn(4L);
		when(favoritoRepository.save(any(Favorito.class))).thenAnswer(inv -> inv.getArgument(0));
		when(obraRepository.findAllById(any())).thenReturn(List.of(dune));

		assertEquals(5, service.anadir("a@a.com", 5L).getPosicion());
	}

	@Test
	void anadirObraInexistenteLanzaError() {
		when(obraRepository.findById(5L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> service.anadir("a@a.com", 5L));
	}

	@Test
	void anadirObraSinTipoLanzaError() {
		when(obraRepository.findById(5L)).thenReturn(Optional.of(obra(5L, "Sin tipo", null)));

		assertThrows(IllegalArgumentException.class, () -> service.anadir("a@a.com", 5L));
	}

	@Test
	void anadirObraQueYaEsFavoritaLanzaError() {
		when(obraRepository.findById(5L)).thenReturn(Optional.of(obra(5L, "Dune", TipoObra.LIBRO)));
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L))
				.thenReturn(Optional.of(new Favorito(1L, 5L, TipoObra.LIBRO, 1)));

		assertThrows(IllegalArgumentException.class, () -> service.anadir("a@a.com", 5L));
	}

	// ---------- Quitar ----------

	@Test
	void quitarRecompactaLasPosicionesDeLaCategoria() {
		Favorito quitado = new Favorito(1L, 5L, TipoObra.LIBRO, 1);
		Favorito segundo = new Favorito(1L, 6L, TipoObra.LIBRO, 2);
		Favorito tercero = new Favorito(1L, 7L, TipoObra.LIBRO, 3);
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L)).thenReturn(Optional.of(quitado));
		when(favoritoRepository.findByUsuarioIdAndTipoOrderByPosicionAsc(1L, TipoObra.LIBRO))
				.thenReturn(List.of(segundo, tercero));

		service.quitar("a@a.com", 5L);

		verify(favoritoRepository).delete(quitado);
		assertEquals(1, segundo.getPosicion());
		assertEquals(2, tercero.getPosicion());
		verify(favoritoRepository).saveAll(any());
	}

	@Test
	void quitarObraQueNoEsFavoritaLanzaError() {
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> service.quitar("a@a.com", 5L));
		verify(favoritoRepository, never()).delete(any());
	}

	// ---------- Sustituir ----------

	@Test
	void sustituirCambiaLaObraYConservaLaPosicion() {
		Favorito actual = new Favorito(1L, 5L, TipoObra.LIBRO, 2);
		Obra nueva = obra(6L, "Nueva", TipoObra.LIBRO);
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L)).thenReturn(Optional.of(actual));
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 6L)).thenReturn(Optional.empty());
		when(obraRepository.findById(6L)).thenReturn(Optional.of(nueva));
		when(obraRepository.findAllById(any())).thenReturn(List.of(nueva));

		FavoritoResponse r = service.sustituir("a@a.com", 5L, 6L);

		assertEquals(6L, actual.getObraId());
		assertEquals(2, r.getPosicion());
		verify(favoritoRepository).save(actual);
	}

	@Test
	void sustituirPorLaMismaObraLanzaError() {
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L))
				.thenReturn(Optional.of(new Favorito(1L, 5L, TipoObra.LIBRO, 1)));

		assertThrows(IllegalArgumentException.class, () -> service.sustituir("a@a.com", 5L, 5L));
	}

	@Test
	void sustituirPorObraDeOtroTipoLanzaError() {
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L))
				.thenReturn(Optional.of(new Favorito(1L, 5L, TipoObra.LIBRO, 1)));
		when(obraRepository.findById(6L)).thenReturn(Optional.of(obra(6L, "Peli", TipoObra.PELICULA)));

		assertThrows(IllegalArgumentException.class, () -> service.sustituir("a@a.com", 5L, 6L));
		verify(favoritoRepository, never()).save(any());
	}

	@Test
	void sustituirPorObraInexistenteLanzaError() {
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L))
				.thenReturn(Optional.of(new Favorito(1L, 5L, TipoObra.LIBRO, 1)));
		when(obraRepository.findById(6L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> service.sustituir("a@a.com", 5L, 6L));
	}

	@Test
	void sustituirPorObraQueYaEsFavoritaLanzaError() {
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L))
				.thenReturn(Optional.of(new Favorito(1L, 5L, TipoObra.LIBRO, 1)));
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 6L))
				.thenReturn(Optional.of(new Favorito(1L, 6L, TipoObra.LIBRO, 2)));
		when(obraRepository.findById(6L)).thenReturn(Optional.of(obra(6L, "Otra", TipoObra.LIBRO)));

		assertThrows(IllegalArgumentException.class, () -> service.sustituir("a@a.com", 5L, 6L));
	}

	@Test
	void sustituirObraQueNoEsFavoritaLanzaError() {
		when(favoritoRepository.findByUsuarioIdAndObraId(1L, 5L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> service.sustituir("a@a.com", 5L, 6L));
	}

	// ---------- Reordenar (el caso que dio problemas en el Sprint 4) ----------

	@Test
	void reordenarAsignaLasPosicionesSegunElNuevoOrden() {
		Favorito a = new Favorito(1L, 5L, TipoObra.LIBRO, 1);
		Favorito b = new Favorito(1L, 6L, TipoObra.LIBRO, 2);
		when(favoritoRepository.findByUsuarioIdAndTipoOrderByPosicionAsc(1L, TipoObra.LIBRO))
				.thenReturn(new ArrayList<>(List.of(a, b)));
		when(obraRepository.findAllById(any())).thenReturn(List.of());

		service.reordenar("a@a.com", TipoObra.LIBRO, List.of(6L, 5L));

		assertEquals(1, b.getPosicion());
		assertEquals(2, a.getPosicion());
		verify(favoritoRepository).saveAll(any());
	}

	@Test
	void reordenarConUnNumeroDistintoDeObrasLanzaError() {
		when(favoritoRepository.findByUsuarioIdAndTipoOrderByPosicionAsc(1L, TipoObra.LIBRO))
				.thenReturn(List.of(new Favorito(1L, 5L, TipoObra.LIBRO, 1), new Favorito(1L, 6L, TipoObra.LIBRO, 2)));

		assertThrows(IllegalArgumentException.class,
				() -> service.reordenar("a@a.com", TipoObra.LIBRO, List.of(5L)));
	}

	@Test
	void reordenarConLaListaNulaLanzaError() {
		when(favoritoRepository.findByUsuarioIdAndTipoOrderByPosicionAsc(1L, TipoObra.LIBRO)).thenReturn(List.of());

		assertThrows(IllegalArgumentException.class, () -> service.reordenar("a@a.com", TipoObra.LIBRO, null));
	}

	@Test
	void reordenarConObrasRepetidasLanzaError() {
		when(favoritoRepository.findByUsuarioIdAndTipoOrderByPosicionAsc(1L, TipoObra.LIBRO))
				.thenReturn(List.of(new Favorito(1L, 5L, TipoObra.LIBRO, 1), new Favorito(1L, 6L, TipoObra.LIBRO, 2)));

		assertThrows(IllegalArgumentException.class,
				() -> service.reordenar("a@a.com", TipoObra.LIBRO, List.of(5L, 5L)));
	}

	@Test
	void reordenarConUnaObraQueNoEsFavoritaLanzaError() {
		when(favoritoRepository.findByUsuarioIdAndTipoOrderByPosicionAsc(1L, TipoObra.LIBRO))
				.thenReturn(List.of(new Favorito(1L, 5L, TipoObra.LIBRO, 1), new Favorito(1L, 6L, TipoObra.LIBRO, 2)));

		assertThrows(IllegalArgumentException.class,
				() -> service.reordenar("a@a.com", TipoObra.LIBRO, List.of(5L, 99L)));
	}

	// ---------- Consultar ----------

	@Test
	void misFavoritosDevuelveLosDelUsuarioConSuTitulo() {
		Obra dune = obra(5L, "Dune", TipoObra.LIBRO);
		when(favoritoRepository.findByUsuarioIdOrderByTipoAscPosicionAsc(1L))
				.thenReturn(List.of(new Favorito(1L, 5L, TipoObra.LIBRO, 1)));
		when(obraRepository.findAllById(any())).thenReturn(List.of(dune));

		List<FavoritoResponse> r = service.misFavoritos("a@a.com");

		assertEquals(1, r.size());
		assertEquals("Dune", r.get(0).getTitulo());
	}

	@Test
	void favoritosDeUsuarioIgnoraLosQueApuntanAUnaObraBorrada() {
		when(favoritoRepository.findByUsuarioIdOrderByTipoAscPosicionAsc(2L))
				.thenReturn(List.of(new Favorito(2L, 99L, TipoObra.LIBRO, 1)));
		when(obraRepository.findAllById(any())).thenReturn(List.of());

		assertEquals(0, service.favoritosDeUsuario(2L).size());
	}
}
