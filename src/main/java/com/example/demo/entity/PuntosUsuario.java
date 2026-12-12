package com.example.demo.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

// Una fila = una concesión de puntos. "clave" tiene la forma ACCION:referencia (p. ej. VALORACION:12).
// La restricción única impide dar dos veces los mismos puntos por lo mismo.
@Entity
@Table(name = "puntos_usuario", uniqueConstraints = @UniqueConstraint(columnNames = { "usuario_id", "clave" }))
public class PuntosUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "usuario_id", nullable = false)
	private Long usuarioId;

	@Column(nullable = false, length = 100)
	private String clave;

	@Column(nullable = false)
	private int puntos;

	@Column(nullable = false)
	private LocalDateTime fecha = LocalDateTime.now();

	public PuntosUsuario() {
	}

	public PuntosUsuario(Long usuarioId, String clave, int puntos) {
		this.usuarioId = usuarioId;
		this.clave = clave;
		this.puntos = puntos;
		this.fecha = LocalDateTime.now();
	}

	public Long getId() { return id; }
	public Long getUsuarioId() { return usuarioId; }
	public String getClave() { return clave; }
	public int getPuntos() { return puntos; }
	public LocalDateTime getFecha() { return fecha; }
}