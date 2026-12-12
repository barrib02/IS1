package com.example.demo.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

// Logro conseguido por un usuario. La restricción única impide duplicarlo.
@Entity
@Table(name = "logros_usuario", uniqueConstraints = @UniqueConstraint(columnNames = { "usuario_id", "logro" }))
public class LogroUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "usuario_id", nullable = false)
	private Long usuarioId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private TipoLogro logro;

	@Column(nullable = false)
	private LocalDateTime fecha = LocalDateTime.now();

	public LogroUsuario() {
	}

	public LogroUsuario(Long usuarioId, TipoLogro logro) {
		this.usuarioId = usuarioId;
		this.logro = logro;
		this.fecha = LocalDateTime.now();
	}

	public Long getId() { return id; }
	public Long getUsuarioId() { return usuarioId; }
	public TipoLogro getLogro() { return logro; }
	public LocalDateTime getFecha() { return fecha; }
}