package com.example.demo.service;

import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class CacheBusquedaExterna {

	private final int capacidad;
	private final long duracionMillis;
	private final Clock reloj;

	private record Entrada(String json, long caducidad) {
	}

	private final Map<String, Entrada> entradas = new LinkedHashMap<>(16, 0.75f, true);

	public CacheBusquedaExterna() {

		this(200, Duration.ofMinutes(10), Clock.systemUTC());
	}

	CacheBusquedaExterna(int capacidad, Duration duracion, Clock reloj) {

		if (capacidad <= 0 || duracion.isNegative() || duracion.isZero()) {

			throw new IllegalArgumentException("Configuración de caché inválida");
		}

		this.capacidad = capacidad;
		this.duracionMillis = duracion.toMillis();
		this.reloj = reloj;
	}

	public synchronized Optional<String> obtener(String clave) {

		Entrada entrada = entradas.get(clave);

		if (entrada == null) {
			return Optional.empty();
		}

		if (reloj.millis() >= entrada.caducidad()) {

			entradas.remove(clave);

			return Optional.empty();
		}

		return Optional.of(entrada.json());
	}

	public synchronized void guardar(String clave, String json) {

		if (clave == null || json == null || json.isBlank()) {
			return;
		}

		long ahora = reloj.millis();

		entradas.values().removeIf(entrada -> ahora >= entrada.caducidad());

		entradas.put(clave, new Entrada(json, ahora + duracionMillis));

		while (entradas.size() > capacidad) {

			String primera = entradas.keySet().iterator().next();

			entradas.remove(primera);
		}
	}

	public synchronized int tamano() {
		return entradas.size();
	}

	public synchronized void limpiar() {
		entradas.clear();
	}
}