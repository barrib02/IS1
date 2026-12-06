
package com.example.demo.entity;

import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
public class Usuario {

	// Identificador único del usuario.
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// Nombre del usuario.
	@Column(nullable = false)
	private String nombre;

	// Correo electrónico único.
	@Column(nullable = false, unique = true)
	private String email;

	// Contraseña cifrada con BCrypt.
	@Column(nullable = false)
	private String password;

	// H6.1 - Indica si el correo está verificado.
	@Column(nullable = false)
	private boolean emailVerificado = false;

	// H6.1 - Token para verificar el correo.
	@Column(unique = true)
	private String tokenVerificacion;

	// H6.1 - Fecha de caducidad del token.
	@Column(name = "token_expiracion")
	private LocalDateTime tokenExpiracion;

	// H6.3 - Recuperación de contraseña.
	@Column(name = "token_recuperacion", unique = true, length = 64)
	private String tokenRecuperacion;

	@Column(name = "token_recuperacion_expiracion")
	private LocalDateTime tokenRecuperacionExpiracion;

	@Column(length = 500)
	private String biografia;
	// H4.2 - URL de la foto de perfil
	@Column(name = "foto_perfil_url")
	private String fotoPerfilUrl;

	// H4.4 - URL del banner
	@Column(name = "banner_url")
	private String bannerUrl;

	@Enumerated(EnumType.STRING)
	private RolUsuario rol = RolUsuario.USUARIO;

	@Column(nullable = false)
	private boolean suspendido = false;

	@Column(name = "pais", length = 2, nullable = false)
	private String pais = "ES";

	public boolean isSuspendido() {
		return suspendido;
	}

	public void setSuspendido(boolean suspendido) {
		this.suspendido = suspendido;
	}

	// Constructor vacío necesario para JPA.
	public Usuario() {
	}

	// Constructor para registrar usuarios.
	public Usuario(String nombre, String email, String password) {
		this.nombre = nombre;
		this.email = email;
		this.password = password;
		this.emailVerificado = false;
	}

	// GETTERS Y SETTERS

	public Long getId() {
		return id;
	}

	public RolUsuario getRol() {
		return rol;
	}

	public void setRol(RolUsuario rol) {
		this.rol = rol;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public boolean isEmailVerificado() {
		return emailVerificado;
	}

	public void setEmailVerificado(boolean emailVerificado) {
		this.emailVerificado = emailVerificado;
	}

	public String getTokenVerificacion() {
		return tokenVerificacion;
	}

	public void setTokenVerificacion(String tokenVerificacion) {
		this.tokenVerificacion = tokenVerificacion;
	}

	public LocalDateTime getTokenExpiracion() {
		return tokenExpiracion;
	}

	public void setTokenExpiracion(LocalDateTime tokenExpiracion) {
		this.tokenExpiracion = tokenExpiracion;
	}

	public String getBiografia() {
		return this.biografia;
	}

	public void setBiografia(String bio) {
		this.biografia = bio;
	}

	public String getFotoPerfilUrl() {
		return fotoPerfilUrl;
	}

	public void setFotoPerfilUrl(String fotoPerfilUrl) {
		this.fotoPerfilUrl = fotoPerfilUrl;
	}

	public String getBannerUrl() {
		return bannerUrl;
	}

	public void setBannerUrl(String bannerUrl) {
		this.bannerUrl = bannerUrl;
	}

	// H5.3 - Privacidad del perfil.

	// Conservamos el campo anterior por compatibilidad.
	@Column(name = "perfil_publico")
	private Boolean perfilPublico = true;

	@Enumerated(EnumType.STRING)
	@Column(name = "privacidad_perfil", length = 20)
	private PrivacidadPerfil privacidadPerfil;

	public PrivacidadPerfil getPrivacidadPerfil() {

		if (privacidadPerfil != null) {
			return privacidadPerfil;
		}

		// Compatibilidad con los usuarios registrados anteriormente.
		return Boolean.FALSE.equals(perfilPublico) ? PrivacidadPerfil.PRIVADO : PrivacidadPerfil.PUBLICO;
	}

	public void setPrivacidadPerfil(PrivacidadPerfil privacidadPerfil) {

		if (privacidadPerfil == null) {
			throw new IllegalArgumentException("La privacidad del perfil es obligatoria");
		}

		this.privacidadPerfil = privacidadPerfil;
		this.perfilPublico = privacidadPerfil == PrivacidadPerfil.PUBLICO;
	}

	public boolean isPerfilPublico() {
		return getPrivacidadPerfil() == PrivacidadPerfil.PUBLICO;
	}

	public void setPerfilPublico(boolean perfilPublico) {

		setPrivacidadPerfil(perfilPublico ? PrivacidadPerfil.PUBLICO : PrivacidadPerfil.PRIVADO);
	}

	public String getTokenRecuperacion() {
		return tokenRecuperacion;
	}

	public void setTokenRecuperacion(String tokenRecuperacion) {
		this.tokenRecuperacion = tokenRecuperacion;
	}

	public LocalDateTime getTokenRecuperacionExpiracion() {
		return tokenRecuperacionExpiracion;
	}

	public void setTokenRecuperacionExpiracion(LocalDateTime tokenRecuperacionExpiracion) {

		this.tokenRecuperacionExpiracion = tokenRecuperacionExpiracion;
	}

	public String getPais() {
		return pais == null || pais.isBlank() ? "ES" : pais;
	}

	public void setPais(String pais) {
		this.pais = pais;
	}
}
