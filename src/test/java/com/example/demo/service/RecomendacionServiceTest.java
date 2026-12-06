package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Spy;
import org.junit.jupiter.api.AfterEach;

import com.example.demo.dto.SearchResultDTO;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoUsuarioObra;
import com.example.demo.entity.Favorito;
import com.example.demo.entity.GeneroObra;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.EstadoUsuarioObraRepository;
import com.example.demo.repository.FavoritoRepository;
import com.example.demo.repository.ObraRepository;
import com.example.demo.repository.ValoracionRepository;

@ExtendWith(MockitoExtension.class)
class RecomendacionServiceTest {

	@Mock
	private ObraRepository obraRepository;

	@Mock
	private ValoracionRepository valoracionRepository;

	@Mock
	private FavoritoRepository favoritoRepository;

	@Mock
	private EstadoUsuarioObraRepository estadoRepository;

	@Mock
	private SimilaresExternasService similaresExternasService;
	@InjectMocks
	private RecomendacionService recomendacionService;

	@Spy
	private EjecutorBusquedaExterna ejecutor = new EjecutorBusquedaExterna();

	@AfterEach
	void cerrarEjecutor() {
		ejecutor.cerrar();
	}

	private Obra obra(Long id, GeneroObra... generos) {

		Obra obra = new Obra();

		obra.setId(id);
		obra.setTitulo("Obra " + id);
		obra.setTipo(TipoObra.LIBRO);
		obra.setValidada(true);
		obra.getGeneros().addAll(Set.of(generos));
		obra.setImagenUrl("https://example.com/portada.jpg");
		return obra;
	}

	private Valoracion valoracion(Long obraId, int puntuacion) {

		Valoracion valoracion = new Valoracion();

		valoracion.setUsuarioId(1L);
		valoracion.setObraId(obraId);
		valoracion.setPuntuacion(puntuacion);

		return valoracion;
	}

	private Favorito favorito(Long obraId) {

		Favorito favorito = new Favorito();

		favorito.setUsuarioId(1L);
		favorito.setObraId(obraId);

		return favorito;
	}

	private EstadoUsuarioObra estado(Long obraId, EstadoObra estadoObra) {

		EstadoUsuarioObra estado = new EstadoUsuarioObra();

		estado.setUsuarioId(1L);
		estado.setObraId(obraId);
		estado.setEstado(estadoObra);

		return estado;
	}

	private void prepararValoracionPositiva(Obra base, List<Obra> candidatas) {

		when(valoracionRepository.findByUsuarioId(1L)).thenReturn(List.of(valoracion(base.getId(), 5)));

		when(obraRepository.buscarObrasConTodosLosGeneros(anyCollection())).thenReturn(List.of(base));

		when(obraRepository.buscarCandidatasRecomendaciones(anyCollection(), anyCollection())).thenReturn(candidatas);
	}

	@Test
	void debeRechazarUsuarioNulo() {

		assertThrows(IllegalArgumentException.class, () -> recomendacionService.recomendar(null));

		verifyNoInteractions(obraRepository, valoracionRepository, favoritoRepository, estadoRepository);
	}

	@Test
	void debeDevolverListaVaciaSinPreferencias() {

		assertTrue(recomendacionService.recomendar(1L).isEmpty());

		verifyNoInteractions(obraRepository);
	}

	@Test
	void debeRecomendarSegunValoracionesPositivas() {

		Obra base = obra(1L, GeneroObra.FANTASIA);
		Obra candidata = obra(2L, GeneroObra.FANTASIA);

		prepararValoracionPositiva(base, List.of(candidata));

		List<SearchResultDTO> resultado = recomendacionService.recomendar(1L);

		assertEquals(1, resultado.size());
		assertEquals(2L, resultado.get(0).getId());
	}

	@Test
	void debeRecomendarSegunObrasFavoritas() {

		Obra base = obra(1L, GeneroObra.AVENTURA);
		Obra candidata = obra(2L, GeneroObra.AVENTURA);

		when(favoritoRepository.findByUsuarioIdOrderByTipoAscPosicionAsc(1L)).thenReturn(List.of(favorito(1L)));

		when(obraRepository.buscarObrasConTodosLosGeneros(anyCollection())).thenReturn(List.of(base));

		when(obraRepository.buscarCandidatasRecomendaciones(anyCollection(), anyCollection()))
				.thenReturn(List.of(candidata));

		assertEquals(2L, recomendacionService.recomendar(1L).get(0).getId());
	}

	@Test
	void debeRecomendarUtilizandoGenerosDinamicos() {

		Obra base = obra(1L);
		base.getGenerosExternos().add("CLASICOS");

		Obra candidata = obra(2L);
		candidata.getGenerosExternos().add("CLASICOS");

		prepararValoracionPositiva(base, List.of(candidata));

		List<SearchResultDTO> resultado = recomendacionService.recomendar(1L);

		assertEquals(1, resultado.size());

		assertEquals(List.of("CLASICOS"), resultado.get(0).getGenerosCompartidos());
	}

	@Test
	void debeOrdenarPorAfinidad() {

		Obra base = obra(1L, GeneroObra.FANTASIA, GeneroObra.AVENTURA);

		Obra menorAfinidad = obra(3L, GeneroObra.FANTASIA);

		Obra mayorAfinidad = obra(2L, GeneroObra.FANTASIA, GeneroObra.AVENTURA);

		prepararValoracionPositiva(base, List.of(menorAfinidad, mayorAfinidad));

		List<SearchResultDTO> resultado = recomendacionService.recomendar(1L);

		assertEquals(2L, resultado.get(0).getId());
		assertEquals(3L, resultado.get(1).getId());
	}

	@Test
	void debeExcluirObrasYaValoradas() {

		Obra base = obra(1L, GeneroObra.FANTASIA);
		Obra candidata = obra(2L, GeneroObra.FANTASIA);

		prepararValoracionPositiva(base, List.of(base, candidata));

		List<SearchResultDTO> resultado = recomendacionService.recomendar(1L);

		assertEquals(1, resultado.size());
		assertEquals(2L, resultado.get(0).getId());
	}

	@Test
	void debeExcluirObrasConsumidasYAbandonadas() {

		Obra base = obra(1L, GeneroObra.FANTASIA);

		prepararValoracionPositiva(base, List.of(obra(2L, GeneroObra.FANTASIA), obra(3L, GeneroObra.FANTASIA),
				obra(4L, GeneroObra.FANTASIA), obra(5L, GeneroObra.FANTASIA)));

		when(estadoRepository.findByUsuarioId(1L)).thenReturn(List.of(estado(2L, EstadoObra.COMPLETADA),
				estado(3L, EstadoObra.ABANDONADA), estado(4L, EstadoObra.EN_CURSO), estado(5L, EstadoObra.PENDIENTE)));

		List<SearchResultDTO> resultado = recomendacionService.recomendar(1L);

		assertEquals(1, resultado.size());
		assertEquals(5L, resultado.get(0).getId());
	}

	@Test
	void debeExcluirObrasSinValidar() {

		Obra base = obra(1L, GeneroObra.FANTASIA);
		Obra candidata = obra(2L, GeneroObra.FANTASIA);

		candidata.setValidada(false);

		prepararValoracionPositiva(base, List.of(candidata));

		assertTrue(recomendacionService.recomendar(1L).isEmpty());
	}

	@Test
	void noDebeRecomendarGenerosConValoracionesNegativas() {

		Obra base = obra(1L, GeneroObra.TERROR);

		when(valoracionRepository.findByUsuarioId(1L)).thenReturn(List.of(valoracion(1L, 1)));

		when(obraRepository.buscarObrasConTodosLosGeneros(anyCollection())).thenReturn(List.of(base));

		assertTrue(recomendacionService.recomendar(1L).isEmpty());

		verify(obraRepository, never()).buscarCandidatasRecomendaciones(anyCollection(), anyCollection());
	}

	@Test
	void debeLimitarLasRecomendacionesADoce() {

		Obra base = obra(1L, GeneroObra.FANTASIA);

		List<Obra> candidatas = new ArrayList<>();

		for (long id = 2; id <= 25; id++) {

			candidatas.add(obra(id, GeneroObra.FANTASIA));
		}

		prepararValoracionPositiva(base, candidatas);

		assertEquals(12, recomendacionService.recomendar(1L).size());
	}

	@Test
	void debeRecalcularAlCambiarUnaValoracion() {

		Obra base = obra(1L, GeneroObra.FANTASIA);
		Obra candidata = obra(2L, GeneroObra.FANTASIA);

		when(valoracionRepository.findByUsuarioId(1L)).thenReturn(List.of(valoracion(1L, 5)),
				List.of(valoracion(1L, 1)));

		when(obraRepository.buscarObrasConTodosLosGeneros(anyCollection())).thenReturn(List.of(base));

		when(obraRepository.buscarCandidatasRecomendaciones(anyCollection(), anyCollection()))
				.thenReturn(List.of(candidata));

		assertEquals(1, recomendacionService.recomendar(1L).size());

		assertTrue(recomendacionService.recomendar(1L).isEmpty());

		verify(valoracionRepository, times(2)).findByUsuarioId(1L);
	}

	private Obra referenciaExterna(Long id) {

		Obra obra = obra(id, GeneroObra.FANTASIA);

		obra.setFuenteApi("TMDB");
		obra.setIdExterno("671");
		obra.setTipo(TipoObra.PELICULA);

		return obra;
	}

	private SearchResultDTO resultadoExterno(String idExterno, String genero) {

		SearchResultDTO dto = new SearchResultDTO(null, "Película " + idExterno, "PELICULA");

		dto.setFuenteApi("TMDB");
		dto.setIdExterno(idExterno);
		dto.setGenerosCompartidos(List.of(genero));
		dto.setImagenUrl("https://example.com/portada.jpg");
		return dto;
	}

	@Test
	void debeRecomendarObrasExternas() {

		Obra base = referenciaExterna(1L);

		prepararValoracionPositiva(base, List.of());

		when(similaresExternasService.obtener("TMDB", "671", TipoObra.PELICULA))
				.thenReturn(List.of(resultadoExterno("672", "FANTASIA")));

		List<SearchResultDTO> resultado = recomendacionService.recomendar(1L);

		assertEquals(1, resultado.size());
		assertEquals("672", resultado.get(0).getIdExterno());
		assertNull(resultado.get(0).getId());
	}

	@Test
	void debeCombinarObrasInternasYExternas() {

		Obra base = referenciaExterna(1L);
		Obra interna = obra(2L, GeneroObra.FANTASIA);

		prepararValoracionPositiva(base, List.of(interna));

		when(similaresExternasService.obtener("TMDB", "671", TipoObra.PELICULA))
				.thenReturn(List.of(resultadoExterno("672", "FANTASIA")));

		List<SearchResultDTO> resultado = recomendacionService.recomendar(1L);

		assertEquals(2, resultado.size());
	}

	@Test
	void debeConservarInternasSiFallaLaApi() {

		Obra base = referenciaExterna(1L);
		Obra interna = obra(2L, GeneroObra.FANTASIA);

		prepararValoracionPositiva(base, List.of(interna));

		when(similaresExternasService.obtener("TMDB", "671", TipoObra.PELICULA))
				.thenThrow(new RuntimeException("API no disponible"));

		List<SearchResultDTO> resultado = recomendacionService.recomendar(1L);

		assertEquals(1, resultado.size());
		assertEquals(2L, resultado.get(0).getId());
	}

	@Test
	void debeEvitarDuplicadosEntreNeonYApi() {

		Obra base = referenciaExterna(1L);

		Obra interna = referenciaExterna(2L);
		interna.setIdExterno("672");

		prepararValoracionPositiva(base, List.of(interna));

		when(similaresExternasService.obtener("TMDB", "671", TipoObra.PELICULA))
				.thenReturn(List.of(resultadoExterno("672", "FANTASIA")));

		List<SearchResultDTO> resultado = recomendacionService.recomendar(1L);

		assertEquals(1, resultado.size());
		assertEquals(2L, resultado.get(0).getId());
	}

	@Test
	void debeExcluirReferenciasExternasYaValoradas() {

		Obra base = referenciaExterna(1L);

		prepararValoracionPositiva(base, List.of());

		when(obraRepository.findAllById(any())).thenReturn(List.of(base));

		when(similaresExternasService.obtener("TMDB", "671", TipoObra.PELICULA))
				.thenReturn(List.of(resultadoExterno("671", "FANTASIA"), resultadoExterno("672", "FANTASIA")));

		List<SearchResultDTO> resultado = recomendacionService.recomendar(1L);

		assertEquals(1, resultado.size());
		assertEquals("672", resultado.get(0).getIdExterno());
	}

	@Test
	void debeDescartarExternasSinAfinidad() {

		Obra base = referenciaExterna(1L);

		prepararValoracionPositiva(base, List.of());

		when(similaresExternasService.obtener("TMDB", "671", TipoObra.PELICULA))
				.thenReturn(List.of(resultadoExterno("672", "Terror")));

		assertTrue(recomendacionService.recomendar(1L).isEmpty());
	}

	@Test
	void debeExcluirObrasSinPortada() {

		Obra base = obra(1L, GeneroObra.FANTASIA);
		Obra candidata = obra(2L, GeneroObra.FANTASIA);

		candidata.setImagenUrl(null);

		prepararValoracionPositiva(base, List.of(candidata));

		assertTrue(recomendacionService.recomendar(1L).isEmpty());
	}

	@Test
	void debeExcluirObrasConPortadaVacia() {

		Obra base = obra(1L, GeneroObra.FANTASIA);
		Obra candidata = obra(2L, GeneroObra.FANTASIA);

		candidata.setImagenUrl("   ");

		prepararValoracionPositiva(base, List.of(candidata));

		assertTrue(recomendacionService.recomendar(1L).isEmpty());
	}

	@Test
	void debeExcluirExternasSinPortada() {

		Obra base = referenciaExterna(1L);

		prepararValoracionPositiva(base, List.of());

		SearchResultDTO externa = resultadoExterno("672", "FANTASIA");

		externa.setImagenUrl(null);

		when(similaresExternasService.obtener("TMDB", "671", TipoObra.PELICULA)).thenReturn(List.of(externa));

		assertTrue(recomendacionService.recomendar(1L).isEmpty());
	}
}