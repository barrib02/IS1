package com.example.demo.service;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.ModeradorDTO;
import com.example.demo.entity.RolUsuario;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.UsuarioRepository;

// H8.1 - Nombrar y quitar moderadores. Solo pueden hacerlo los propios moderadores.
@Service
public class GestionModeradoresService {

	private static final int MAX_RESULTADOS = 20;

	private final UsuarioRepository usuarios;
	private final PerfilService perfilService;

	public GestionModeradoresService(UsuarioRepository usuarios, PerfilService perfilService) {
		this.usuarios = usuarios;
		this.perfilService = perfilService;
	}

	// Moderadores actuales.
	@Transactional(readOnly = true)
	public List<ModeradorDTO> listar(String email) {
		Usuario yo = exigirModerador(email);
		return usuarios.findByRolOrderByNombreAsc(RolUsuario.MODERADOR).stream().map(u -> aDto(u, yo)).toList();
	}

	// Busca usuarios por nombre (mínimo 2 letras) para poder nombrarlos.
	@Transactional(readOnly = true)
	public List<ModeradorDTO> buscar(String email, String texto) {
		Usuario yo = exigirModerador(email);
		String limpio = texto == null ? "" : texto.trim();
		if (limpio.length() < 2) {
			return List.of();
		}
		return usuarios.buscarParaModeracion(limpio, PageRequest.of(0, MAX_RESULTADOS)).stream()
				.map(u -> aDto(u, yo)).toList();
	}

	@Transactional
	public ModeradorDTO darRol(String email, Long id) {
		Usuario yo = exigirModerador(email);
		Usuario objetivo = buscarUsuario(id);
		objetivo.setRol(RolUsuario.MODERADOR);
		return aDto(usuarios.save(objetivo), yo);
	}

	@Transactional
	public ModeradorDTO quitarRol(String email, Long id) {
		Usuario yo = exigirModerador(email);
		if (yo.getId().equals(id)) {
			throw new IllegalArgumentException("No puedes quitarte a ti mismo el rol de moderador");
		}
		Usuario objetivo = buscarUsuario(id);
		objetivo.setRol(RolUsuario.USUARIO);
		return aDto(usuarios.save(objetivo), yo);
	}

	// ---------- auxiliares ----------

	private Usuario exigirModerador(String email) {
		if (!perfilService.esModerador(email)) {
			throw new SecurityException("Solo los moderadores pueden realizar esta acción");
		}
		return perfilService.obtenerUsuarioPorEmail(email);
	}

	private Usuario buscarUsuario(Long id) {
		return usuarios.findById(id).orElseThrow(() -> new NoSuchElementException("Usuario no encontrado"));
	}

	private ModeradorDTO aDto(Usuario u, Usuario yo) {
		return new ModeradorDTO(u.getId(), u.getNombre(), u.getFotoPerfilUrl(),
				u.getRol() == null ? "USUARIO" : u.getRol().name(), u.getId().equals(yo.getId()));
	}
}