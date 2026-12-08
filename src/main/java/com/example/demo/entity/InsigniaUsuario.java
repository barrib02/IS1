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

// Insignia conseguida por un usuario. La restricción única impide duplicarlas.
@Entity
@Table(name = "insignias_usuario", uniqueConstraints = @UniqueConstraint(columnNames = { "usuario_id", "insignia" }))
public class InsigniaUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "usuario_id", nullable = false)
	private Long usuarioId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private TipoInsignia insignia;

	@Column(nullable = false)
	private LocalDateTime fecha = LocalDateTime.now();

	public InsigniaUsuario() {
	}

	public InsigniaUsuario(Long usuarioId, TipoInsignia insignia) {
		this.usuarioId = usuarioId;
		this.insignia = insignia;
		this.fecha = LocalDateTime.now();
	}

	public Long getId() { return id; }
	public Long getUsuarioId() { return usuarioId; }
	public TipoInsignia getInsignia() { return insignia; }
	public LocalDateTime getFecha() { return fecha; }
}