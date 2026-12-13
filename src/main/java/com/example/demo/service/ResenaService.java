
package com.example.demo.service;

import com.example.demo.entity.Resena;
import com.example.demo.repository.ResenaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResenaService {

	private final ResenaRepository resenaRepository;
	private final ActividadService actividadService;

	public ResenaService(ResenaRepository resenaRepository, ActividadService actividadService) {

		this.resenaRepository = resenaRepository;
		this.actividadService = actividadService;
	}

	// Crear una reseña
	// Crear una reseña y registrar la actividad
	@Transactional
	public Resena crearResena(Resena resena) {
		validarTexto(resena.getTexto());
		resena.setId(null);

		Resena resenaGuardada = resenaRepository.save(resena);

		actividadService.registrarActividad(resenaGuardada.getUsuarioId(), resenaGuardada.getObraId(), "RESENA",
				"Ha publicado una reseña");

		return resenaGuardada;
	}

	// Editar una reseña y registrar el cambio.
	@Transactional
	public Resena editarResena(Long id, String texto) {

		validarTexto(texto);

		Resena resena = resenaRepository.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Reseña no encontrada"));

		// Evitamos actividades duplicadas si el texto no cambia.
		if (java.util.Objects.equals(resena.getTexto(), texto)) {

			return resena;
		}

		resena.setTexto(texto);

		Resena guardada = resenaRepository.save(resena);

		actividadService.registrarActividad(guardada.getUsuarioId(), guardada.getObraId(), "RESENA",
				"Ha actualizado su reseña");

		return guardada;
	}

	// Consultar una reseña por su id
	public Resena obtenerResena(Long id) {
		return resenaRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Reseña no encontrada"));
	}

	// Eliminar una reseña
	public void eliminarResena(Long id) {
		if (!resenaRepository.existsById(id)) {
			throw new IllegalArgumentException("Reseña no encontrada");
		}

		resenaRepository.deleteById(id);
	}

	// Validar el límite de 200 palabras
	private void validarTexto(String texto) {
		if (texto == null || texto.trim().isEmpty()) {
			throw new IllegalArgumentException("La reseña no puede estar vacía");
		}

		String[] palabras = texto.trim().split("\\s+");

		if (palabras.length > 200) {
			throw new IllegalArgumentException("La reseña no puede superar las 200 palabras");
		}
	}

	// Buscar la reseña asociada a una valoración
	public Resena obtenerResenaPorValoracion(Long valoracionId) {
		return resenaRepository.findByValoracionId(valoracionId).orElse(null);
	}

	public Resena obtenerResenaPorUsuarioYObra(Long usuarioId, Long obraId) {
		return resenaRepository.findByUsuarioIdAndObraId(usuarioId, obraId).orElse(null);
	}
}
