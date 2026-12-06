package com.example.demo.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import java.util.LinkedHashMap;

import com.example.demo.entity.TipoObra;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.concurrent.CompletableFuture;

import com.example.demo.dto.SearchResultDTO;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoUsuarioObra;
import com.example.demo.entity.Favorito;
import com.example.demo.entity.GeneroObra;
import com.example.demo.entity.Obra;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.EstadoUsuarioObraRepository;
import com.example.demo.repository.FavoritoRepository;
import com.example.demo.repository.ObraRepository;
import com.example.demo.repository.ValoracionRepository;

@Service
public class RecomendacionService {

	private static final int MAXIMO_RECOMENDACIONES = 12;

	private final ObraRepository obraRepository;
	private final ValoracionRepository valoracionRepository;
	private final FavoritoRepository favoritoRepository;
	private final EstadoUsuarioObraRepository estadoRepository;
	private final SimilaresExternasService similaresExternasService;
	private final EjecutorBusquedaExterna ejecutor;

	private final GeneroExternoMapper generoExternoMapper = new GeneroExternoMapper();

	public RecomendacionService(ObraRepository obraRepository, ValoracionRepository valoracionRepository,
			FavoritoRepository favoritoRepository, EstadoUsuarioObraRepository estadoRepository,
			SimilaresExternasService similaresExternasService, EjecutorBusquedaExterna ejecutor) {

		this.obraRepository = obraRepository;
		this.valoracionRepository = valoracionRepository;
		this.favoritoRepository = favoritoRepository;
		this.estadoRepository = estadoRepository;
		this.similaresExternasService = similaresExternasService;
		this.ejecutor = ejecutor;
	}

	@Transactional(readOnly = true)
	public List<SearchResultDTO> recomendar(Long usuarioId) {

		if (usuarioId == null) {
			throw new IllegalArgumentException("El usuario es obligatorio");
		}

		List<Valoracion> valoraciones = valoracionRepository.findByUsuarioId(usuarioId);

		List<Favorito> favoritos = favoritoRepository.findByUsuarioIdOrderByTipoAscPosicionAsc(usuarioId);

		List<EstadoUsuarioObra> estados = estadoRepository.findByUsuarioId(usuarioId);

		Map<Long, Integer> puntosPorObra = new HashMap<>();

		Set<Long> obrasExcluidas = new HashSet<>();

		// Preferencias obtenidas de las valoraciones.
		for (Valoracion valoracion : valoraciones) {

			Long obraId = valoracion.getObraId();

			obrasExcluidas.add(obraId);

			int puntos = puntosValoracion(valoracion.getPuntuacion());

			puntosPorObra.merge(obraId, puntos, Integer::sum);
		}

		// Las obras favoritas aportan puntos adicionales.
		for (Favorito favorito : favoritos) {

			Long obraId = favorito.getObraId();

			obrasExcluidas.add(obraId);

			puntosPorObra.merge(obraId, 3, Integer::sum);
		}

		// No recomendamos obras que ya está consumiendo,
		// ha completado o ha abandonado.
		for (EstadoUsuarioObra estado : estados) {

			if (estado.getEstado() == EstadoObra.EN_CURSO || estado.getEstado() == EstadoObra.COMPLETADA
					|| estado.getEstado() == EstadoObra.ABANDONADA) {

				obrasExcluidas.add(estado.getObraId());
			}
		}

		if (puntosPorObra.isEmpty()) {
			return List.of();
		}

		List<Obra> obrasPreferencias = obraRepository.buscarObrasConTodosLosGeneros(puntosPorObra.keySet());

		Map<String, Integer> preferencias = new HashMap<>();

		// Calculamos la afinidad del usuario con cada género.
		for (Obra obra : obrasPreferencias) {

			if (!obra.isValidada()) {
				continue;
			}

			int puntos = puntosPorObra.getOrDefault(obra.getId(), 0);

			for (String genero : obtenerGeneros(obra)) {

				preferencias.merge(genero, puntos, Integer::sum);
			}
		}

		Set<GeneroObra> generosPositivos = new HashSet<>();
		Set<String> externosPositivos = new HashSet<>();

		// Solo buscamos candidatos de géneros
		// que tengan una afinidad positiva.
		for (Map.Entry<String, Integer> entrada : preferencias.entrySet()) {

			if (entrada.getValue() <= 0) {
				continue;
			}

			String genero = entrada.getKey();

			externosPositivos.add(genero);

			try {
				generosPositivos.add(GeneroObra.valueOf(genero));
			} catch (IllegalArgumentException ignorada) {
				// Es un género dinámico.
			}
		}

		if (generosPositivos.isEmpty() && externosPositivos.isEmpty()) {

			return List.of();
		}

		List<Obra> candidatas = obraRepository.buscarCandidatasRecomendaciones(generosPositivos, externosPositivos);

		List<Obra> seleccionadas = new ArrayList<>();

		for (Obra obra : candidatas) {

			if (!obra.isValidada() || obrasExcluidas.contains(obra.getId())) {

				continue;
			}

			if (calcularAfinidad(obra, preferencias) > 0) {
				seleccionadas.add(obra);
			}
		}

		// Mayor afinidad primero.
		// En caso de empate, obra registrada más recientemente.
		seleccionadas.sort(Comparator.comparingInt((Obra obra) -> calcularAfinidad(obra, preferencias)).reversed()
				.thenComparing(Obra::getId, Comparator.reverseOrder()));

		List<SearchResultDTO> internas = seleccionadas.stream().map(obra -> convertir(obra, preferencias)).toList();

		return combinarRecomendaciones(internas, obrasPreferencias, puntosPorObra, preferencias, obrasExcluidas);
	}

	private int puntosValoracion(Integer puntuacion) {

		if (puntuacion == null) {
			return 0;
		}

		return switch (puntuacion) {
		case 5 -> 5;
		case 4 -> 4;
		case 3 -> 0;
		case 2 -> -2;
		case 1 -> -3;
		case 0 -> -4;
		default -> 0;
		};
	}

	private Set<String> obtenerGeneros(Obra obra) {

		Set<String> generos = new HashSet<>();

		if (obra.getGeneros() != null) {

			for (GeneroObra genero : obra.getGeneros()) {
				generos.add(genero.name());
			}
		}

		if (obra.getGenerosExternos() != null) {
			generos.addAll(obra.getGenerosExternos());
		}

		return generos;
	}

	private int calcularAfinidad(Obra obra, Map<String, Integer> preferencias) {

		int puntos = 0;

		for (String genero : obtenerGeneros(obra)) {

			puntos += preferencias.getOrDefault(genero, 0);
		}

		return puntos;
	}

	private SearchResultDTO convertir(Obra obra, Map<String, Integer> preferencias) {

		SearchResultDTO dto = new SearchResultDTO(obra.getId(), obra.getTitulo(), obra.getTipo().name());

		dto.setFuenteApi(obra.getFuenteApi());
		dto.setIdExterno(obra.getIdExterno());
		dto.setImagenUrl(obra.getImagenUrl());
		dto.setIdioma(obra.getIdioma());

		dto.setGenerosCompartidos(obtenerGeneros(obra).stream()
				.filter(genero -> preferencias.getOrDefault(genero, 0) > 0).sorted().toList());

		return dto;
	}

	private List<SearchResultDTO> combinarRecomendaciones(List<SearchResultDTO> internas, List<Obra> obrasPreferencias,
			Map<Long, Integer> puntosPorObra, Map<String, Integer> preferencias, Set<Long> obrasExcluidas) {

		Map<String, SearchResultDTO> resultados = new LinkedHashMap<>();

		Set<String> clavesExcluidas = new HashSet<>();

		if (!obrasExcluidas.isEmpty()) {

			for (Obra obra : obraRepository.findAllById(obrasExcluidas)) {

				clavesExcluidas
						.add(claveObra(obra.getId(), obra.getFuenteApi(), obra.getIdExterno(), obra.getTipo().name()));
			}
		}

		// Incorporamos primero las obras del catálogo propio.
		for (SearchResultDTO dto : internas) {

			resultados.put(claveResultado(dto), dto);
		}

		// Elegimos como máximo tres referencias externas.
		List<Obra> referencias = obrasPreferencias.stream().filter(Obra::isValidada)
				.filter(o -> o.getFuenteApi() != null).filter(o -> o.getIdExterno() != null)
				.filter(o -> puntosPorObra.getOrDefault(o.getId(), 0) > 0)
				.sorted(Comparator.comparingInt((Obra o) -> puntosPorObra.getOrDefault(o.getId(), 0)).reversed()
						.thenComparing(Obra::getId))
				.limit(3).toList();

		List<CompletableFuture<List<SearchResultDTO>>> futuros = new ArrayList<>();

		// Lanzamos las consultas simultáneamente.
		for (Obra referencia : referencias) {

			String fuente = referencia.getFuenteApi();
			String idExterno = referencia.getIdExterno();
			TipoObra tipo = referencia.getTipo();

			futuros.add(ejecutor.ejecutar(() -> similaresExternasService.obtener(fuente, idExterno, tipo)));
		}

		// Procesamos los resultados en el orden original.
		for (CompletableFuture<List<SearchResultDTO>> futuro : futuros) {

			try {

				List<SearchResultDTO> similares = futuro.join();

				if (similares == null) {
					continue;
				}

				for (SearchResultDTO dto : similares) {

					if (dto == null || dto.getIdExterno() == null || dto.getFuenteApi() == null
							|| dto.getTipo() == null) {

						continue;
					}

					String clave = claveResultado(dto);

					if (clavesExcluidas.contains(clave)) {
						continue;
					}

					Set<String> generos = normalizarGenerosCompartidos(dto);

					int afinidad = generos.stream().mapToInt(g -> preferencias.getOrDefault(g, 0)).sum();

					if (afinidad <= 0) {
						continue;
					}

					dto.setGenerosCompartidos(
							generos.stream().filter(g -> preferencias.getOrDefault(g, 0) > 0).sorted().toList());

					resultados.putIfAbsent(clave, dto);
				}

			} catch (RuntimeException error) {

				// Si una API falla, conservamos las recomendaciones
				// del catálogo y las obtenidas de otras APIs.
			}
		}

		return resultados.values().stream().filter(dto -> dto.getImagenUrl() != null && !dto.getImagenUrl().isBlank())
				.sorted(Comparator.comparingInt((SearchResultDTO dto) -> afinidadResultado(dto, preferencias))
						.reversed())
				.limit(MAXIMO_RECOMENDACIONES).toList();
	}

	private Set<String> normalizarGenerosCompartidos(SearchResultDTO dto) {

		Set<String> resultado = new HashSet<>();

		List<String> generos = dto.getGenerosCompartidos();

		if (generos == null) {
			return resultado;
		}

		for (GeneroObra genero : generoExternoMapper.convertirGeneros(generos)) {

			resultado.add(genero.name());
		}

		resultado.addAll(generoExternoMapper.convertirGenerosDesconocidos(generos));

		// Conservamos también los nombres del enum
		// que ya vienen normalizados desde TMDB.
		for (String genero : generos) {

			if (genero == null) {
				continue;
			}

			try {

				resultado.add(GeneroObra.valueOf(genero).name());

			} catch (IllegalArgumentException ignorada) {
			}
		}

		return resultado;
	}

	private int afinidadResultado(SearchResultDTO dto, Map<String, Integer> preferencias) {

		if (dto.getGenerosCompartidos() == null) {
			return 0;
		}

		return dto.getGenerosCompartidos().stream().distinct().mapToInt(g -> preferencias.getOrDefault(g, 0)).sum();
	}

	private String claveResultado(SearchResultDTO dto) {

		return claveObra(dto.getId(), dto.getFuenteApi(), dto.getIdExterno(), dto.getTipo());
	}

	private String claveObra(Long id, String fuente, String idExterno, String tipo) {

		if (fuente != null && idExterno != null) {

			return fuente + ":" + tipo + ":" + idExterno;
		}

		return "NEON:" + id;
	}
}