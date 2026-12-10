package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.dto.ArchivoExportado;
import com.example.demo.entity.InsigniaUsuario;
import com.example.demo.entity.Lista;
import com.example.demo.entity.ListaObra;
import com.example.demo.entity.Obra;
import com.example.demo.entity.Resena;
import com.example.demo.entity.TipoInsignia;
import com.example.demo.entity.TipoObra;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.InsigniaUsuarioRepository;
import com.example.demo.repository.ListaObraRepository;
import com.example.demo.repository.ListaRepository;
import com.example.demo.repository.ObraRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.ValoracionRepository;

/**
 * Pruebas de ExportacionService para listas, reseñas e insignias (H9.x), y de los
 * detalles de formato (CSV con comillas y BOM, JSON con caracteres escapados).
 *
 * Caja negra: contenido y nombre del archivo exportado para cada tipo de dato y formato.
 * Caja blanca: listas vacías, obras que ya no existen, reseñas con y sin puntuación,
 * insignias conseguidas y no conseguidas, formato nulo (por defecto CSV) y escapes JSON.
 */
class ExportacionServiceCompletoTest {

	private PerfilService perfil;
	private ListaRepository listas;
	private ListaObraRepository items;
	private ValoracionRepository valoraciones;
	private ResenaRepository resenas;
	private ObraRepository obras;
	private InsigniaUsuarioRepository insignias;
	private ExportacionService servicio;

	@BeforeEach
	void preparar() {
		perfil = mock(PerfilService.class);
		listas = mock(ListaRepository.class);
		items = mock(ListaObraRepository.class);
		valoraciones = mock(ValoracionRepository.class);
		resenas = mock(ResenaRepository.class);
		obras = mock(ObraRepository.class);
		insignias = mock(InsigniaUsuarioRepository.class);
		servicio = new ExportacionService(perfil, listas, items, valoraciones, resenas, obras);
		ReflectionTestUtils.setField(servicio, "insigniaRepository", insignias);

		Usuario u = new Usuario();
		ReflectionTestUtils.setField(u, "id", 1L);
		when(perfil.obtenerUsuarioPorEmail("a@a.com")).thenReturn(u);
	}

	private String texto(ArchivoExportado a) {
		return new String(a.contenido(), StandardCharsets.UTF_8);
	}

	private Obra obra(Long id, String titulo, TipoObra tipo) {
		Obra o = new Obra();
		o.setId(id);
		o.setTitulo(titulo);
		o.setTipo(tipo);
		return o;
	}

	private Lista lista(Long id, String nombre, String descripcion, boolean publica) {
		Lista l = new Lista(1L, nombre, publica);
		ReflectionTestUtils.setField(l, "id", id);
		l.setDescripcion(descripcion);
		return l;
	}

	// ---------- Listas ----------

	@Test
	void exportarListasIncluyeUnaFilaPorObraYUnaPorListaVacia() {
		Lista conObras = lista(1L, "Favoritas", "Mis libros", true);
		Lista vacia = lista(2L, "Vacía", null, false);
		when(listas.findByUsuarioId(1L)).thenReturn(List.of(conObras, vacia));
		when(items.findByListaId(1L)).thenReturn(List.of(new ListaObra(1L, 10L), new ListaObra(1L, 99L)));
		when(items.findByListaId(2L)).thenReturn(List.of());
		when(obras.findAllById(any())).thenReturn(List.of(obra(10L, "Dune", TipoObra.LIBRO)));

		String csv = texto(servicio.exportarListas("a@a.com", "csv"));

		assertTrue(csv.startsWith("﻿"));
		assertTrue(csv.contains("\"lista\";\"descripcion\";\"publica\";\"obraId\";\"titulo\";\"tipo\""));
		assertTrue(csv.contains("\"Favoritas\";\"Mis libros\";\"Sí\";\"10\";\"Dune\";\"LIBRO\""));
		// Obra que ya no existe: título y tipo vacíos.
		assertTrue(csv.contains("\"Favoritas\";\"Mis libros\";\"Sí\";\"99\";\"\";\"\""));
		// Lista vacía: aparece igualmente.
		assertTrue(csv.contains("\"Vacía\";\"\";\"No\";\"\";\"\";\"\""));
	}

	@Test
	void exportarListasEnJsonDevuelveUnArrayConLasColumnas() {
		Lista l = lista(1L, "Fav", "d", false);
		when(listas.findByUsuarioId(1L)).thenReturn(List.of(l));
		when(items.findByListaId(1L)).thenReturn(List.of(new ListaObra(1L, 10L)));
		when(obras.findAllById(any())).thenReturn(List.of(obra(10L, "Dune", TipoObra.LIBRO)));

		ArchivoExportado a = servicio.exportarListas("a@a.com", "JSON");

		assertTrue(a.nombre().startsWith("shelfie-listas-"));
		assertTrue(a.nombre().endsWith(".json"));
		assertTrue(a.contentType().startsWith("application/json"));
		String json = texto(a);
		assertTrue(json.startsWith("["));
		assertTrue(json.contains("\"lista\": \"Fav\""));
		assertTrue(json.contains("\"titulo\": \"Dune\""));
	}

	// ---------- Valoraciones ----------

	@Test
	void sinValoracionesElCsvSoloTieneLaCabecera() {
		when(valoraciones.findByUsuarioId(1L)).thenReturn(List.of());
		when(obras.findAllById(any())).thenReturn(List.of());

		String csv = texto(servicio.exportarValoraciones("a@a.com", null));

		assertEquals(1, csv.split("\r\n").length);
	}

	@Test
	void sinValoracionesElJsonEsUnArrayVacio() {
		when(valoraciones.findByUsuarioId(1L)).thenReturn(List.of());
		when(obras.findAllById(any())).thenReturn(List.of());

		assertEquals("[\n]", texto(servicio.exportarValoraciones("a@a.com", "json")));
	}

	@Test
	void unaValoracionDeUnaObraBorradaSeExportaConTituloVacio() {
		when(valoraciones.findByUsuarioId(1L)).thenReturn(List.of(new Valoracion(1L, 50L, 4, 1L)));
		when(obras.findAllById(any())).thenReturn(List.of());

		String csv = texto(servicio.exportarValoraciones("a@a.com", "csv"));

		assertTrue(csv.contains("\"50\";\"\";\"\";\"4\""));
	}

	// ---------- Reseñas ----------

	@Test
	void exportarResenasUneLaPuntuacionCuandoExiste() {
		when(resenas.findByUsuarioId(1L)).thenReturn(List.of(new Resena(1L, 10L, "Genial", 1L),
				new Resena(2L, 11L, "Regular", 1L)));
		when(valoraciones.findByUsuarioId(1L)).thenReturn(List.of(new Valoracion(1L, 10L, 5, 1L)));
		when(obras.findAllById(any())).thenReturn(
				List.of(obra(10L, "Dune", TipoObra.LIBRO), obra(11L, "Alien", null)));

		String csv = texto(servicio.exportarResenas("a@a.com", "csv"));

		assertTrue(csv.contains("\"10\";\"Dune\";\"LIBRO\";\"5\";\"Genial\""));
		assertTrue(csv.contains("\"11\";\"Alien\";\"\";\"\";\"Regular\""));
	}

	@Test
	void unaResenaDeTextoNuloSeExportaVacia() {
		Resena r = new Resena(1L, 10L, null, 1L);
		when(resenas.findByUsuarioId(1L)).thenReturn(List.of(r));
		when(valoraciones.findByUsuarioId(1L)).thenReturn(List.of());
		when(obras.findAllById(any())).thenReturn(List.of(obra(10L, "Dune", TipoObra.LIBRO)));

		assertTrue(texto(servicio.exportarResenas("a@a.com", "csv")).contains("\"\"\r\n"));
	}

	// ---------- Insignias ----------

	@Test
	void exportarInsigniasListaTodasIndicandoCuantasSeHanConseguido() {
		TipoInsignia ganada = TipoInsignia.values()[0];
		when(insignias.findByUsuarioId(1L)).thenReturn(List.of(new InsigniaUsuario(1L, ganada)));

		String csv = texto(servicio.exportarInsignias("a@a.com", "csv"));

		// Cabecera + una fila por cada tipo de insignia.
		assertEquals(TipoInsignia.values().length + 1, csv.split("\r\n").length);
		assertTrue(csv.contains("\"" + ganada.name() + "\";\"" + ganada.getNombre() + "\""));
		assertTrue(csv.contains("\"Sí\""));
		if (TipoInsignia.values().length > 1) {
			assertTrue(csv.contains("\"No\";\"\""));
		}
	}

	@Test
	void exportarInsigniasEnJson() {
		when(insignias.findByUsuarioId(1L)).thenReturn(List.of());

		String json = texto(servicio.exportarInsignias("a@a.com", "json"));

		assertTrue(json.contains("\"conseguida\": \"No\""));
		assertFalse(json.contains("\"conseguida\": \"Sí\""));
	}

	// ---------- Formato y escapes ----------

	@Test
	void elJsonEscapaComillasBarrasYSaltosDeLinea() {
		Lista l = lista(1L, "A \"b\" \\ c\n d\t e\r f \u0001", "x", false);
		when(listas.findByUsuarioId(1L)).thenReturn(List.of(l));
		when(items.findByListaId(1L)).thenReturn(List.of());
		when(obras.findAllById(any())).thenReturn(List.of());

		String json = texto(servicio.exportarListas("a@a.com", "json"));

		assertTrue(json.contains("A \\\"b\\\" \\\\ c\\n d\\t e\\r f \\u0001"));
	}

	@Test
	void elCsvDuplicaLasComillasYNeutralizaFormulas() {
		Lista l = lista(1L, "+suma", "dice \"hola\"", false);
		when(listas.findByUsuarioId(1L)).thenReturn(List.of(l));
		when(items.findByListaId(1L)).thenReturn(List.of());
		when(obras.findAllById(any())).thenReturn(List.of());

		String csv = texto(servicio.exportarListas("a@a.com", "csv"));

		assertTrue(csv.contains("\"'+suma\""));
		assertTrue(csv.contains("\"dice \"\"hola\"\"\""));
	}
}
