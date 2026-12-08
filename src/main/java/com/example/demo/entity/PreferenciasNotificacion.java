package com.example.demo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Preferencias de notificaciones de un usuario (H5.1).
@Entity
@Table(name = "preferencias_notificacion")
public class PreferenciasNotificacion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "usuario_id", nullable = false, unique = true)
	private Long usuarioId;

	private boolean comentarios = true;
	private boolean likes = true;
	private boolean seguidores = true;
	private boolean solicitudes = true;
	private boolean insignias = true;
	private boolean moderacion = true;
	private boolean avisosNavegador = false;

	public PreferenciasNotificacion() {
	}

	public PreferenciasNotificacion(Long usuarioId) {
		this.usuarioId = usuarioId;
	}

	public Long getId() {
		return id;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public boolean isComentarios() {
		return comentarios;
	}

	public void setComentarios(boolean comentarios) {
		this.comentarios = comentarios;
	}

	public boolean isLikes() {
		return likes;
	}

	public void setLikes(boolean likes) {
		this.likes = likes;
	}

	public boolean isSeguidores() {
		return seguidores;
	}

	public void setSeguidores(boolean seguidores) {
		this.seguidores = seguidores;
	}

	public boolean isSolicitudes() {
		return solicitudes;
	}

	public void setSolicitudes(boolean solicitudes) {
		this.solicitudes = solicitudes;
	}

	public boolean isInsignias() {
		return insignias;
	}

	public void setInsignias(boolean insignias) {
		this.insignias = insignias;
	}

	public boolean isModeracion() {
		return moderacion;
	}

	public void setModeracion(boolean moderacion) {
		this.moderacion = moderacion;
	}

	public boolean isAvisosNavegador() {
		return avisosNavegador;
	}

	public void setAvisosNavegador(boolean avisosNavegador) {
		this.avisosNavegador = avisosNavegador;
	}
}