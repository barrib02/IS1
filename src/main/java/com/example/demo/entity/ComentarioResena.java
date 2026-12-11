package com.example.demo.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

// Comentario que un usuario escribe sobre una reseña (H7.3).
@Entity
@Table(name = "comentarios_resena", indexes = {
		@Index(name = "idx_comentarios_resena", columnList = "resena_id") })
public class ComentarioResena {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "resena_id", nullable = false)
	private Long resenaId;

	// Autor del comentario.
	@Column(name = "usuario_id", nullable = false)
	private Long usuarioId;

	@Column(nullable = false, length = 500)
	private String texto;

	@Column(nullable = false)
	private LocalDateTime fecha = LocalDateTime.now();

	// true si el autor lo ha editado después de publicarlo.
	@Column(nullable = false)
	private boolean editado = false;

	// Constructor vacío necesario para JPA.
	public ComentarioResena() {
	}

	public ComentarioResena(Long resenaId, Long usuarioId, String texto) {
		this.resenaId = resenaId;
		this.usuarioId = usuarioId;
		this.texto = texto;
		this.fecha = LocalDateTime.now();
		this.editado = false;
	}

	public Long getId() { return id; }

	public Long getResenaId() { return resenaId; }

	public Long getUsuarioId() { return usuarioId; }

	public String getTexto() { return texto; }
	public void setTexto(String texto) { this.texto = texto; }

	public LocalDateTime getFecha() { return fecha; }

	public boolean isEditado() { return editado; }
	public void setEditado(boolean editado) { this.editado = editado; }
}
