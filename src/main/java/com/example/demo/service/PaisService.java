package com.example.demo.service;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.Map;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.entity.Usuario;
import com.example.demo.repository.UsuarioRepository;

@Service
public class PaisService {

	private static final Set<String> PAISES = Set.copyOf(Arrays.asList(Locale.getISOCountries()));

	private final UsuarioRepository usuarioRepository;
	private final PerfilService perfilService;

	public PaisService(UsuarioRepository usuarioRepository, PerfilService perfilService) {

		this.usuarioRepository = usuarioRepository;
		this.perfilService = perfilService;
	}

	public String obtenerPais(String email) {

		return perfilService.obtenerUsuarioPorEmail(email).getPais();
	}

	@Transactional
	public String actualizarPais(String email, String pais) {

		if (pais == null) {
			throw new IllegalArgumentException("El país es obligatorio");
		}

		String codigo = pais.trim().toUpperCase(Locale.ROOT);

		if (!PAISES.contains(codigo)) {
			throw new IllegalArgumentException("El país seleccionado no es válido");
		}

		Usuario usuario = perfilService.obtenerUsuarioPorEmail(email);

		usuario.setPais(codigo);

		usuarioRepository.save(usuario);

		return codigo;
	}

	public List<Map<String, String>> obtenerPaises() {

		Locale espanol = Locale.forLanguageTag("es");

		return PAISES.stream()
				.map(codigo -> Map.of("codigo", codigo, "nombre",
						new Locale.Builder().setRegion(codigo).build().getDisplayCountry(espanol)))
				.sorted(Comparator.comparing(mapa -> mapa.get("nombre"), java.text.Collator.getInstance(espanol)))
				.toList();
	}
}