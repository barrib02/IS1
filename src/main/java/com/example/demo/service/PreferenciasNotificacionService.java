package com.example.demo.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.PreferenciasNotificacionDTO;
import com.example.demo.entity.PreferenciasNotificacion;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.PreferenciasNotificacionRepository;

@Service
public class PreferenciasNotificacionService {

	private final PreferenciasNotificacionRepository repository;
	private final PerfilService perfilService;

	public PreferenciasNotificacionService(PreferenciasNotificacionRepository repository, PerfilService perfilService) {
		this.repository = repository;
		this.perfilService = perfilService;
	}

	// Si el usuario nunca ha configurado nada: todo activado salvo los avisos del
	// navegador.
	@Transactional(readOnly = true)
	public PreferenciasNotificacionDTO obtener(String email) {
		Usuario usuario = perfilService.obtenerUsuarioPorEmail(email);
		return repository.findByUsuarioId(usuario.getId()).map(this::aDto)
				.orElse(new PreferenciasNotificacionDTO(true, true, true, true, true, true, false));
	}

	@Transactional
	public PreferenciasNotificacionDTO actualizar(String email, PreferenciasNotificacionDTO dto) {
		Usuario usuario = perfilService.obtenerUsuarioPorEmail(email);
		PreferenciasNotificacion p = repository.findByUsuarioId(usuario.getId())
				.orElseGet(() -> new PreferenciasNotificacion(usuario.getId()));
		p.setComentarios(dto.comentarios());
		p.setLikes(dto.likes());
		p.setSeguidores(dto.seguidores());
		p.setSolicitudes(dto.solicitudes());
		p.setInsignias(dto.insignias());
		p.setModeracion(dto.moderacion());
		p.setAvisosNavegador(dto.avisosNavegador());
		return aDto(repository.save(p));
	}

	// ¿Debe generarse una notificación de este tipo para este usuario?
	@Transactional(readOnly = true)
	public boolean permite(Long usuarioId, String tipo) {
		if (usuarioId == null || tipo == null) {
			return true;
		}
		PreferenciasNotificacion p = repository.findByUsuarioId(usuarioId).orElse(null);
		if (p == null) {
			return true;
		}
		return switch (tipo) {
		case "COMENTARIO_RESENA" -> p.isComentarios();
		case "LIKE_RESENA" -> p.isLikes();
		case "NUEVO_SEGUIDOR" -> p.isSeguidores();
		case "SOLICITUD_SEGUIMIENTO", "SOLICITUD_ACEPTADA" -> p.isSolicitudes();
		case "INSIGNIA" -> p.isInsignias();
		case "OBRA_VALIDADA", "OBRA_RECHAZADA", "CONTENIDO_ELIMINADO" -> p.isModeracion();
		default -> true;
		};
	}

	private PreferenciasNotificacionDTO aDto(PreferenciasNotificacion p) {
		return new PreferenciasNotificacionDTO(p.isComentarios(), p.isLikes(), p.isSeguidores(), p.isSolicitudes(),
				p.isInsignias(), p.isModeracion(), p.isAvisosNavegador());
	}
}