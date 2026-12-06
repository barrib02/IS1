package com.example.demo.service;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.example.demo.entity.GeneroObra;

@Component
public class GeneroExternoMapper {

	public Set<GeneroObra> convertirGeneros(List<String> generos) {

		Set<GeneroObra> resultado = new HashSet<>();

		if (generos == null) {
			return resultado;
		}

		for (String genero : generos) {

			if (genero == null || genero.isBlank()) {
				continue;
			}

			// Google Books puede incluir varias categorias
			// separadas por barras.
			for (String parte : genero.split("/")) {
				convertirGenero(parte, resultado);
			}
		}

		return resultado;
	}

	private void convertirGenero(String genero, Set<GeneroObra> resultado) {

		String nombre = normalizar(genero);

		switch (nombre) {

		case "action", "accion" -> resultado.add(GeneroObra.ACCION);

		case "adventure", "aventura" -> resultado.add(GeneroObra.AVENTURA);

		case "action & adventure", "accion y aventura" -> {
			resultado.add(GeneroObra.ACCION);
			resultado.add(GeneroObra.AVENTURA);
		}

		case "fantasy", "fantasia" -> resultado.add(GeneroObra.FANTASIA);

		case "horror", "terror" -> resultado.add(GeneroObra.TERROR);

		case "science fiction", "ciencia ficcion" -> resultado.add(GeneroObra.CIENCIA_FICCION);

		case "sci-fi & fantasy", "ciencia ficcion y fantasia" -> {
			resultado.add(GeneroObra.CIENCIA_FICCION);
			resultado.add(GeneroObra.FANTASIA);
		}

		case "romance", "romantica" -> resultado.add(GeneroObra.ROMANCE);

		case "crime", "crimen" -> resultado.add(GeneroObra.CRIMEN);

		case "mystery", "misterio" -> resultado.add(GeneroObra.MISTERIO);

		case "drama" -> resultado.add(GeneroObra.DRAMA);

		case "thriller", "thrillers", "suspense" -> resultado.add(GeneroObra.THRILLER);

		case "comedy", "comedia", "humor" -> resultado.add(GeneroObra.COMEDIA);

		case "animation", "animacion" -> resultado.add(GeneroObra.ANIMACION);

		case "documentary", "documental" -> resultado.add(GeneroObra.DOCUMENTAL);

		case "music", "musical", "musica" -> resultado.add(GeneroObra.MUSICAL);

		case "war", "belica", "belico" -> resultado.add(GeneroObra.BELICO);

		case "western", "westerns" -> resultado.add(GeneroObra.WESTERN);

		case "history", "historical", "historia", "historico" -> resultado.add(GeneroObra.HISTORICO);

		case "soap", "telenovela" -> resultado.add(GeneroObra.TELENOVELA);

		case "anime" -> resultado.add(GeneroObra.ANIME);

		case "reality" -> resultado.add(GeneroObra.REALITY);

		case "young adult fiction", "juvenil" -> resultado.add(GeneroObra.JUVENIL);

		case "kids", "juvenile fiction", "infantil" -> resultado.add(GeneroObra.INFANTIL);

		case "essays", "ensayo" -> resultado.add(GeneroObra.ENSAYO);

		case "poetry", "poesia" -> resultado.add(GeneroObra.POESIA);

		case "self-help", "autoayuda" -> resultado.add(GeneroObra.AUTOAYUDA);

		case "rpg", "role-playing", "role-playing (rpg)" -> resultado.add(GeneroObra.RPG);

		case "shooter" -> resultado.add(GeneroObra.SHOOTER);

		case "strategy", "estrategia" -> resultado.add(GeneroObra.ESTRATEGIA);

		case "platformer", "plataformas" -> resultado.add(GeneroObra.PLATAFORMAS);

		case "puzzle" -> resultado.add(GeneroObra.PUZZLE);

		case "simulation", "simulacion" -> resultado.add(GeneroObra.SIMULACION);

		case "sports", "deportes" -> resultado.add(GeneroObra.DEPORTES);

		case "racing", "carreras" -> resultado.add(GeneroObra.CARRERAS);

		case "sandbox" -> resultado.add(GeneroObra.SANDBOX);

		case "survival", "supervivencia" -> resultado.add(GeneroObra.SURVIVAL);

		case "massively multiplayer", "multiplayer", "multijugador" -> resultado.add(GeneroObra.MULTIJUGADOR);

		default -> {
			// Ignoramos los generos desconocidos.
		}
		}
	}

	private String normalizar(String texto) {

		return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
				.replaceAll("\\s+", " ").trim();
	}

	public Set<String> convertirGenerosDesconocidos(List<String> generos) {

		Set<String> resultado = new HashSet<>();

		if (generos == null) {
			return resultado;
		}

		for (String genero : generos) {

			if (genero == null || genero.isBlank()) {
				continue;
			}

			for (String parte : genero.split("/")) {

				String nombre = normalizar(parte);

				if (nombre.isBlank() || nombre.equals("general") || nombre.equals("unknown")
						|| nombre.equals("desconocido")) {
					continue;
				}

				Set<GeneroObra> conocidos = new HashSet<>();

				convertirGenero(parte, conocidos);

				if (!conocidos.isEmpty()) {
					continue;
				}

				String generoNormalizado = switch (nombre) {

				case "fiction", "ficcion" -> "FICCION";

				case "classics", "clasicos" -> "CLASICOS";

				case "comics & graphic novels", "comics", "novelas graficas", "comic" -> "COMICS";

				case "superheroes", "superheroe" -> "SUPERHEROES";

				default ->
					nombre.toUpperCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "_").replaceAll("^_+|_+$", "");
				};

				if (!generoNormalizado.isBlank() && generoNormalizado.length() <= 120) {

					resultado.add(generoNormalizado);
				}
			}
		}

		return resultado;
	}
}