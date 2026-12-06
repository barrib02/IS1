package com.example.demo.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.example.demo.repository.PopularidadRepository;

@Service
public class PopularidadService {

	private final PopularidadRepository popularidadRepository;

	public PopularidadService(PopularidadRepository popularidadRepository) {

		this.popularidadRepository = popularidadRepository;
	}

	// Calcula la popularidad interna de varias obras.
	public Map<Long, Long> calcularPopularidad(List<Long> ids) {

		Map<Long, Long> popularidades = new HashMap<>();

		if (ids == null || ids.isEmpty()) {
			return popularidades;
		}

		// Evita identificadores nulos y duplicados.
		List<Long> idsValidos = ids.stream().filter(Objects::nonNull).distinct().toList();

		if (idsValidos.isEmpty()) {
			return popularidades;
		}

		// Las obras sin interacciones tienen popularidad cero.
		for (Long id : idsValidos) {
			popularidades.put(id, 0L);
		}

		// Recupera todas las popularidades en una consulta.
		List<Object[]> resultados = popularidadRepository.calcularPopularidad(idsValidos);

		for (Object[] fila : resultados) {

			Long id = ((Number) fila[0]).longValue();
			Long puntos = ((Number) fila[1]).longValue();

			popularidades.put(id, puntos);
		}

		return popularidades;
	}
}