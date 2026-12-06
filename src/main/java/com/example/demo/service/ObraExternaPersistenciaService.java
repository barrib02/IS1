package com.example.demo.service;

import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.entity.EstadoValidacion;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;
import com.example.demo.repository.ObraRepository;
import java.util.Set;

import com.example.demo.entity.GeneroObra;

@Service
public class ObraExternaPersistenciaService {

	private final ObraRepository obraRepository;

	public ObraExternaPersistenciaService(ObraRepository obraRepository) {
		this.obraRepository = obraRepository;
	}

	// Mantiene la compatibilidad con las llamadas existentes.
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public Obra guardarReferencia(String fuenteApi, String idExterno, TipoObra tipo, String titulo) {

		return guardarReferencia(fuenteApi, idExterno, tipo, titulo, null);
	}

	// Guarda una referencia externa incluyendo su idioma.
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public Obra guardarReferencia(String fuenteApi, String idExterno, TipoObra tipo, String titulo, String idioma) {

		return guardarReferencia(fuenteApi, idExterno, tipo, titulo, idioma, Set.of());
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public Obra guardarReferencia(String fuenteApi, String idExterno, TipoObra tipo, String titulo, String idioma,
			Set<GeneroObra> generos) {

		return guardarReferencia(fuenteApi, idExterno, tipo, titulo, idioma, generos, Set.of());
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public Obra guardarReferencia(String fuenteApi, String idExterno, TipoObra tipo, String titulo, String idioma,
			Set<GeneroObra> generos, Set<String> generosExternos) {

		Obra obra = new Obra();

		obra.setFuenteApi(fuenteApi);
		obra.setIdExterno(idExterno);
		obra.setTipo(tipo);
		obra.setTitulo(titulo.trim());

		String idiomaNormalizado = normalizarIdioma(idioma);

		if (idiomaNormalizado != null) {
			obra.setIdioma(idiomaNormalizado);
		}

		if (generos != null) {
			obra.getGeneros().addAll(generos);
		}

		if (generosExternos != null) {
			obra.getGenerosExternos().addAll(generosExternos);
		}

		obra.setValidada(true);
		obra.setEstadoValidacion(EstadoValidacion.VALIDADA);

		return obraRepository.saveAndFlush(obra);
	}

	// Completa los metadatos de una referencia existente.
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public Obra completarMetadatos(Long id, String idioma, Set<GeneroObra> generos) {

		return completarMetadatos(id, idioma, generos, Set.of());
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public Obra completarMetadatos(Long id, String idioma, Set<GeneroObra> generos, Set<String> generosExternos) {

		Obra obra = obraRepository.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("La referencia externa no existe"));

		boolean modificada = false;

		String idiomaNormalizado = normalizarIdioma(idioma);

		if ((obra.getIdioma() == null || obra.getIdioma().isBlank()) && idiomaNormalizado != null) {

			obra.setIdioma(idiomaNormalizado);
			modificada = true;
		}

		if (generos != null && !generos.isEmpty()) {

			if (obra.getGeneros().addAll(generos)) {
				modificada = true;
			}
		}

		if (generosExternos != null && !generosExternos.isEmpty()) {

			if (obra.getGenerosExternos().addAll(generosExternos)) {
				modificada = true;
			}
		}

		if (modificada) {
			return obraRepository.saveAndFlush(obra);
		}

		return obra;
	}

	private String normalizarIdioma(String idioma) {

		if (idioma == null || idioma.isBlank()) {
			return null;
		}

		String normalizado = idioma.trim().toLowerCase(Locale.ROOT);

		return normalizado.matches("[a-z]{2,3}") ? normalizado : null;
	}
}