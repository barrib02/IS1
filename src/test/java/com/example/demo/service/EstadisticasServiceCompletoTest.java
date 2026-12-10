package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.dto.CompletadaResponse;
import com.example.demo.dto.EstadisticasResponse;
import com.example.demo.dto.MesConteo;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoUsuarioObra;
import com.example.demo.entity.GeneroObra;
import com.example.demo.entity.Obra;
import com.example.demo.entity.PeriodoEstadistica;
import com.example.demo.entity.TipoObra;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.EstadoUsuarioObraRepository;

/**
 * Pruebas complementarias de EstadisticasService (H7.x): totales por tipo, géneros
 * favoritos, lista de completadas, calendario mensual y últimos 12 meses.
 *
 * Caja negra: resultados para periodos distintos, mes inválido y tipo de filtro.
 * Caja blanca: obras sin tipo, límite de 5 géneros, filtro por tipo, meses fuera de
 * rango y los cuatro tipos en el acumulado mensual.
 */
class EstadisticasServiceCompletoTest {

	private EstadoUsuarioObraRepository repo;
	private EstadisticasService servicio;

	@BeforeEach
	void preparar() {
		repo = mock(EstadoUsuarioObraRepository.class);
		PerfilService perfil = mock(PerfilService.class);
		servicio = new EstadisticasService(repo, perfil);
		Usuario u = new Usuario();
		ReflectionTestUtils.setField(u, "id", 1L);
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(u);
	}

	private Obra obra(Long id, String titulo, TipoObra tipo) {
		Obra o = new Obra();
		o.setId(id);
		o.setTitulo(titulo);
		o.setTipo(tipo);
		return o;
	}

	private Object[] fila(LocalDateTime fecha, Obra obra) {
		EstadoUsuarioObra e = new EstadoUsuarioObra(1L, obra.getId(), EstadoObra.COMPLETADA);
		e.setFechaCompletada(fecha);
		return new Object[] { e, obra };
	}

	@Test
	void obtenerCuentaCadaTipoIgnoraLasObrasSinTipoYLimitaLosGeneros() {
		when(repo.contarPorTipo(eq(1L), eq(EstadoObra.COMPLETADA), eq(false), any())).thenReturn(List.of(
				new Object[] { TipoObra.SERIE, 4L }, new Object[] { TipoObra.VIDEOJUEGO, 2L },
				new Object[] { null, 9L }));
		List<Object[]> generos = new ArrayList<>();
		GeneroObra[] g = GeneroObra.values();
		for (int i = 0; i < 7; i++) {
			generos.add(new Object[] { g[i], (long) (10 - i) });
		}
		when(repo.contarGeneros(eq(1L), eq(EstadoObra.COMPLETADA), eq(false), any())).thenReturn(generos);

		EstadisticasResponse r = servicio.obtener("a@a.com", PeriodoEstadistica.MES);

		assertEquals("MES", r.getPeriodo());
		assertEquals(0, r.getLibrosLeidos());
		assertEquals(4, r.getSeriesCompletadas());
		assertEquals(2, r.getVideojuegosCompletados());
		assertEquals(5, r.getGenerosFavoritos().size());
		assertEquals(10, r.getGenerosFavoritos().get(0).getTotal());
	}

	@Test
	void completadasDevuelveTodasSiNoSeFiltraPorTipo() {
		LocalDateTime f = LocalDateTime.now().minusDays(1);
		when(repo.completadasEntre(eq(1L), eq(EstadoObra.COMPLETADA), any(), any())).thenReturn(
				List.of(fila(f, obra(1L, "Dune", TipoObra.LIBRO)), fila(f, obra(2L, "Alien", TipoObra.PELICULA)),
						fila(f, obra(3L, "Sin tipo", null))));

		List<CompletadaResponse> r = servicio.completadas("a@a.com", null, PeriodoEstadistica.SEMANA);

		assertEquals(3, r.size());
		assertEquals("", r.get(2).getTipo());
		assertEquals(f.toString(), r.get(0).getFecha());
	}

	@Test
	void completadasFiltraPorElTipoPedido() {
		LocalDateTime f = LocalDateTime.now().minusDays(1);
		when(repo.completadasEntre(eq(1L), eq(EstadoObra.COMPLETADA), any(), any())).thenReturn(
				List.of(fila(f, obra(1L, "Dune", TipoObra.LIBRO)), fila(f, obra(2L, "Alien", TipoObra.PELICULA))));

		List<CompletadaResponse> r = servicio.completadas("a@a.com", TipoObra.PELICULA, PeriodoEstadistica.TODO);

		assertEquals(1, r.size());
		assertEquals("Alien", r.get(0).getTitulo());
	}

	@Test
	void calendarioDevuelveLasObrasDelMes() {
		LocalDateTime f = LocalDateTime.of(2026, 3, 15, 10, 0);
		when(repo.completadasEntre(eq(1L), eq(EstadoObra.COMPLETADA), any(), any()))
				.thenReturn(List.<Object[]>of(fila(f, obra(1L, "Dune", TipoObra.LIBRO))));

		List<CompletadaResponse> r = servicio.calendario("a@a.com", 2026, 3);

		assertEquals(1, r.size());
		assertEquals("LIBRO", r.get(0).getTipo());
	}

	@Test
	void calendarioConMesOAnioInvalidoLanzaExcepcion() {
		assertThrows(IllegalArgumentException.class, () -> servicio.calendario("a@a.com", 2026, 13));
		assertThrows(IllegalArgumentException.class, () -> servicio.calendario("a@a.com", 2026, 0));
	}

	@Test
	void ultimosMesesCuentaLosCuatroTiposYDescartaLoQueNoEncaja() {
		LocalDateTime ahora = LocalDateTime.now();
		LocalDateTime antiguo = ahora.minusMonths(20);
		List<Object[]> filas = new ArrayList<>();
		filas.add(fila(ahora, obra(1L, "L", TipoObra.LIBRO)));
		filas.add(fila(ahora, obra(2L, "P", TipoObra.PELICULA)));
		filas.add(fila(ahora, obra(3L, "S", TipoObra.SERIE)));
		filas.add(fila(ahora, obra(4L, "V", TipoObra.VIDEOJUEGO)));
		filas.add(fila(ahora, obra(5L, "Sin tipo", null)));
		filas.add(fila(antiguo, obra(6L, "Fuera de rango", TipoObra.LIBRO)));
		when(repo.completadasEntre(eq(1L), eq(EstadoObra.COMPLETADA), any(), any())).thenReturn(filas);

		List<MesConteo> meses = servicio.ultimosMeses("a@a.com");

		MesConteo actual = meses.get(11);
		assertEquals(YearMonth.now().toString(), actual.getMes());
		assertEquals(1, actual.getLibros());
		assertEquals(1, actual.getPeliculas());
		assertEquals(1, actual.getSeries());
		assertEquals(1, actual.getVideojuegos());
		long totalLibros = meses.stream().mapToLong(MesConteo::getLibros).sum();
		assertEquals(1, totalLibros);
		assertTrue(meses.get(0).getMes().compareTo(actual.getMes()) < 0);
	}
}
