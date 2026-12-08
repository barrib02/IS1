package com.example.demo.service;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.example.demo.entity.LikeValoracion;
import com.example.demo.entity.Notificacion;
import com.example.demo.entity.Resena;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.LikeValoracionRepository;
import com.example.demo.repository.NotificacionSeguimientoRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.repository.ValoracionRepository;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class LikeValoracionService {

	private final LikeValoracionRepository likeRepository;
	private final UsuarioRepository usuarioRepository;
	private final ValoracionRepository valoracionRepository;
	private final ResenaRepository resenaRepository;
	private final NotificacionSeguimientoRepository notificaciones;

	@Autowired
	private PreferenciasNotificacionService preferencias;

	private static final String TIPO_AVISO = "LIKE_RESENA";

	public LikeValoracionService(LikeValoracionRepository likeRepository, UsuarioRepository usuarioRepository,
			ValoracionRepository valoracionRepository, ResenaRepository resenaRepository,
			NotificacionSeguimientoRepository notificaciones) {

		this.likeRepository = likeRepository;
		this.usuarioRepository = usuarioRepository;
		this.valoracionRepository = valoracionRepository;
		this.resenaRepository = resenaRepository;
		this.notificaciones = notificaciones;
	}

	public long toggleLike(String email, Long valoracionId) {

		Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();

		Optional<LikeValoracion> existente = likeRepository.findByUsuarioIdAndValoracionId(usuario.getId(),
				valoracionId);

		if (existente.isPresent()) {

			likeRepository.delete(existente.get());

		} else {

			likeRepository.save(new LikeValoracion(usuario.getId(), valoracionId));

			avisarLike(usuario, valoracionId);
		}

		return likeRepository.countByValoracionId(valoracionId);
	}

	public long contarLikes(Long valoracionId) {

		return likeRepository.countByValoracionId(valoracionId);
	}

	private void avisarLike(Usuario usuario, Long valoracionId) {

		Valoracion valoracion = valoracionRepository.findById(valoracionId).orElse(null);

		if (valoracion == null) {
			return;
		}

		Resena resena = resenaRepository.findByValoracionId(valoracionId).orElse(null);

		if (resena == null) {
			return;
		}

		Long destinatario = resena.getUsuarioId();

		if (destinatario == null || destinatario.equals(usuario.getId())) {

			return;
		}

		Notificacion aviso = new Notificacion(destinatario, resena.getObraId(), TIPO_AVISO,
				usuario.getNombre() + " le ha dado me gusta a tu reseña");

		aviso.setEmisorId(usuario.getId());

		aviso.setResenaId(resena.getId());
		if (preferencias.permite(destinatario, TIPO_AVISO)) {
			notificaciones.save(aviso);
		}
	}
}