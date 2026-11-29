package com.example.demo.dto;

import java.util.List;

public class ObraRequest {

    private String titulo;
    private String descripcion;
    private String autor;
    private String tipo;
    private boolean coincidenciasRevisadas;
    private List<String> generos;

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        this.autor = autor;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public boolean isCoincidenciasRevisadas() {
        return coincidenciasRevisadas;
    }

    public void setCoincidenciasRevisadas(boolean coincidenciasRevisadas) {
        this.coincidenciasRevisadas = coincidenciasRevisadas;
    }

    public List<String> getGeneros() {
        return generos;
    }

    public void setGeneros(List<String> generos) {
        this.generos = generos;
    }
}