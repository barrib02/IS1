package com.example.demo.service;

import java.util.List;


import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.ComentarioResponse;
import com.example.demo.entity.ComentarioResena;
import com.example.demo.entity.Notificacion;
import com.example.demo.entity.Resena;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.ComentarioResenaRepository;
import com.example.demo.repository.NotificacionSeguimientoRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
// H7.3 - Comentar las reseñas de otros usuarios.
@Service
public class ComentarioService {

	public static final int MAX_TEXTO = 500;
	public static final String TIPO_AVISO = "COMENTARIO_RESENA";

	private final ComentarioResenaRepository comentarios;
	private final ResenaRepository resenas;
	private final UsuarioRepository usuarios;
	// Solo se usa para guardar la notificación (es un JpaRepository<Notificacion, Long>).
	private final NotificacionSeguimientoRepository notificaciones;

	@Autowired
	private PreferenciasNotificacionService preferencias;

	public ComentarioService(ComentarioResenaRepository comentarios, ResenaRepository resenas,
			UsuarioRepository usuarios, NotificacionSeguimientoRepository notificaciones) {
		this.comentarios = comentarios;
		this.resenas = resenas;
		this.usuarios = usuarios;
		this.notificaciones = notificaciones;
	}

	private Usuario porEmail(String email) {
		return usuarios.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
	}

	private ResponseStatusException noEncontrado(String mensaje) {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, mensaje);
	}

	private String limpiar(String texto) {
		String limpio = (texto == null) ? "" : texto.trim();

		if (limpio.isEmpty()) {
			throw new IllegalArgumentException("El comentario no puede estar vacío");
		}
		if (limpio.length() > MAX_TEXTO) {
			throw new IllegalArgumentException("El comentario no puede superar los " + MAX_TEXTO + " caracteres");
		}
		return limpio;
	}

	private ComentarioResponse aDto(ComentarioResena c, Long miId) {
		String autor = usuarios.findById(c.getUsuarioId()).map(Usuario::getNombre).orElse("Usuario eliminado");

		return new ComentarioResponse(c.getId(), c.getResenaId(), c.getUsuarioId(), autor, c.getTexto(), c.getFecha(),
				c.isEditado(), miId != null && miId.equals(c.getUsuarioId()));
	}

	// Comentarios de una reseña. Es público: emailSolicitante puede ser null.
	public List<ComentarioResponse> listar(Long resenaId, String emailSolicitante) {

		if (!resenas.existsById(resenaId)) {
			throw noEncontrado("Reseña no encontrada");
		}

		Long miId = (emailSolicitante == null) ? null
				: usuarios.findByEmail(emailSolicitante).map(Usuario::getId).orElse(null);

		return comentarios.findByResenaIdOrderByFechaAsc(resenaId).stream().map(c -> aDto(c, miId)).toList();
	}

	@Transactional
	public ComentarioResponse crear(String email, Long resenaId, String texto) {

		String limpio = limpiar(texto);
		Usuario autor = porEmail(email);
		Resena resena = resenas.findById(resenaId).orElseThrow(() -> noEncontrado("Reseña no encontrada"));

		ComentarioResena comentario = new ComentarioResena(resenaId, autor.getId(), limpio);
		comentarios.save(comentario);

		avisarAlAutorDeLaResena(resena, autor);

		return aDto(comentario, autor.getId());
	}

	// El autor de la reseña recibe una notificación (salvo que comente su propia reseña).
	private void avisarAlAutorDeLaResena(Resena resena, Usuario comentarista) {

		Long destinatario = resena.getUsuarioId();

		if (destinatario == null || destinatario.equals(comentarista.getId())) {
			return;
		}

		Notificacion aviso = new Notificacion(destinatario, resena.getObraId(), TIPO_AVISO,
				comentarista.getNombre() + " ha comentado tu reseña");
		aviso.setEmisorId(comentarista.getId());
		aviso.setResenaId(resena.getId());
		if (preferencias.permite(destinatario, TIPO_AVISO)) {
			notificaciones.save(aviso);
		}
	}

	@Transactional
	public ComentarioResponse editar(String email, Long comentarioId, String texto) {

		String limpio = limpiar(texto);
		Usuario yo = porEmail(email);
		ComentarioResena comentario = comentarios.findById(comentarioId)
				.orElseThrow(() -> noEncontrado("Comentario no encontrado"));

		if (!comentario.getUsuarioId().equals(yo.getId())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes editar tus propios comentarios");
		}

		comentario.setTexto(limpio);
		comentario.setEditado(true);
		comentarios.save(comentario);

		return aDto(comentario, yo.getId());
	}

	@Transactional
	public void eliminar(String email, Long comentarioId) {

		Usuario yo = porEmail(email);
		ComentarioResena comentario = comentarios.findById(comentarioId)
				.orElseThrow(() -> noEncontrado("Comentario no encontrado"));

		if (!comentario.getUsuarioId().equals(yo.getId())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes eliminar tus propios comentarios");
		}

		comentarios.delete(comentario);
	}
}
