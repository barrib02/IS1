package com.example.demo.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.CreadorRelacionadoResponse;
import com.example.demo.dto.CreadorResponse;
import com.example.demo.dto.SearchResultDTO;
import com.example.demo.entity.Creador;
import com.example.demo.entity.GeneroObra;
import com.example.demo.entity.Obra;
import com.example.demo.repository.CreadorRepository;
import com.example.demo.repository.ObraRepository;

@Service
public class CreadorService {

	private static final int MAX_RELACIONADOS = 6;

	private final CreadorRepository creadorRepository;
	private final ObraRepository obraRepository;

	public CreadorService(CreadorRepository creadorRepository, ObraRepository obraRepository) {
		this.creadorRepository = creadorRepository;
		this.obraRepository = obraRepository;
	}

	public Creador obtenerCreador(Long id) {
		return creadorRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Creador no encontrado"));
	}

	public CreadorResponse obtenerFicha(Long id) {
		Creador creador = creadorRepository.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Creador no encontrado"));

		List<SearchResultDTO> obras = obraRepository.findByCreadorIdOrderByAnioAsc(id).stream()
				.map(o -> new SearchResultDTO(o.getId(), o.getTitulo(), o.getTipo().name())).toList();

		List<SearchResultDTO> destacadas = obtenerDestacadas(id);

		return new CreadorResponse(creador.getId(), creador.getNombre(), creador.getFoto(), creador.getBiografia(),
				obras, destacadas);
	}

	// H3.2 - Las 3 obras más relevantes del creador: las más valoradas por los usuarios.
	// A igualdad de valoraciones, la más antigua primero (orden estable por año).
	public List<SearchResultDTO> obtenerDestacadas(Long creadorId) {
		Map<Long, Long> valoraciones = new HashMap<>();
		List<Object[]> filas = obraRepository.contarValoracionesDeObrasDelCreador(creadorId);
		if (filas != null) {
			for (Object[] fila : filas) {
				valoraciones.put((Long) fila[0], ((Number) fila[1]).longValue());
			}
		}

		return obraRepository.findByCreadorIdOrderByAnioAsc(creadorId).stream()
				.sorted(Comparator.comparingLong((Obra o) -> valoraciones.getOrDefault(o.getId(), 0L)).reversed())
				.limit(3).map(o -> new SearchResultDTO(o.getId(), o.getTitulo(), o.getTipo().name())).toList();
	}

	// H3.3 - Creadores relacionados: dos creadores lo están si sus obras
	// comparten géneros. Se ordenan por nº de géneros compartidos.
	@Transactional(readOnly = true)
	public List<CreadorRelacionadoResponse> obtenerRelacionados(Long creadorId) {
		creadorRepository.findById(creadorId).orElseThrow(() -> new IllegalArgumentException("Creador no encontrado"));

		// Géneros de todas las obras del creador.
		Set<GeneroObra> generosPropios = new HashSet<>();
		for (Obra o : obraRepository.findByCreadorIdOrderByAnioAsc(creadorId)) {
			if (o.getGeneros() != null) {
				generosPropios.addAll(o.getGeneros());
			}
		}
		if (generosPropios.isEmpty()) {
			return List.of();
		}

		// Obras de otros creadores con algún género en común, agrupadas por creador.
		List<Obra> candidatas = obraRepository.buscarObrasDeOtrosCreadoresPorGeneros(generosPropios, creadorId);
		Map<Long, List<Obra>> porCreador = candidatas.stream()
				.collect(Collectors.groupingBy(o -> o.getCreador().getId(), LinkedHashMap::new, Collectors.toList()));

		List<CreadorRelacionadoResponse> resultado = new ArrayList<>();
		for (List<Obra> obras : porCreador.values()) {
			Creador c = obras.get(0).getCreador();

			Set<GeneroObra> compartidos = new TreeSet<>();
			for (Obra o : obras) {
				for (GeneroObra g : o.getGeneros()) {
					if (generosPropios.contains(g)) {
						compartidos.add(g);
					}
				}
			}

			List<SearchResultDTO> proyectos = obras.stream().map(
					o -> new SearchResultDTO(o.getId(), o.getTitulo(), o.getTipo() == null ? "" : o.getTipo().name()))
					.toList();

			resultado.add(new CreadorRelacionadoResponse(c.getId(), c.getNombre(), c.getFoto(),
					compartidos.stream().map(Enum::name).toList(), proyectos));
		}

		resultado.sort((a, b) -> {
			int porGeneros = Integer.compare(b.generosCompartidos().size(), a.generosCompartidos().size());
			return porGeneros != 0 ? porGeneros
					: Integer.compare(b.proyectosCompartidos().size(), a.proyectosCompartidos().size());
		});

		return resultado.stream().limit(MAX_RELACIONADOS).toList();
	}
}