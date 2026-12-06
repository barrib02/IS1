package com.example.demo.dto;

import java.util.List;

public class SearchResultDTO {

	private Long id;
	private String titulo;
	private String tipo;
	// Idioma de la obra devuelta por el buscador.
	private String idioma;
	// Popularidad de la obra según su fuente de origen.
	private Double popularidad;

	// API de origen: TMDB, GOOGLE_BOOKS, RAWG o null para obras manuales.
	private String fuenteApi;

	// Identificador de la obra en la API externa.
	private String idExterno;

	// Imagen de portada o póster.
	private String imagenUrl;

	// Géneros que comparte con la obra de la que se pide la recomendación.
	private List<String> generosCompartidos;

	// Popularidad de la obra dentro de Shelfie.
	private Long popularidadInterna = 0L;

	public SearchResultDTO() {
	}

	public SearchResultDTO(Long num, String tit, String tip) {
		this.id = num;
		this.titulo = tit;
		this.tipo = tip;
	}

	public Long getId() {
		return this.id;
	}

	public void setId(Long num) {
		this.id = num;
	}

	public String getTitulo() {
		return this.titulo;
	}

	public void setTitulo(String tit) {
		this.titulo = tit;
	}

	public String getTipo() {
		return this.tipo;
	}

	public void setTipo(String tip) {
		this.tipo = tip;
	}

	public String getFuenteApi() {
		return fuenteApi;
	}

	public void setFuenteApi(String fuenteApi) {
		this.fuenteApi = fuenteApi;
	}

	public String getIdExterno() {
		return idExterno;
	}

	public void setIdExterno(String idExterno) {
		this.idExterno = idExterno;
	}

	public String getImagenUrl() {
		return imagenUrl;
	}

	public void setImagenUrl(String imagenUrl) {
		this.imagenUrl = imagenUrl;
	}

	public List<String> getGenerosCompartidos() {
		return generosCompartidos;
	}

	public void setGenerosCompartidos(List<String> generosCompartidos) {
		this.generosCompartidos = generosCompartidos;
	}

	public String getIdioma() {
		return idioma;
	}

	public void setIdioma(String idioma) {
		this.idioma = idioma;
	}

	public Double getPopularidad() {
		return popularidad;
	}

	public void setPopularidad(Double popularidad) {
		this.popularidad = popularidad;
	}

	public Long getPopularidadInterna() {
		return popularidadInterna;
	}

	public void setPopularidadInterna(Long popularidadInterna) {
		this.popularidadInterna = popularidadInterna == null ? 0L : popularidadInterna;
	}

}