package com.example.demo.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.NivelResponse;
import com.example.demo.entity.AccionPuntos;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoUsuarioObra;
import com.example.demo.entity.Lista;
import com.example.demo.entity.PuntosUsuario;
import com.example.demo.entity.Resena;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.EstadoUsuarioObraRepository;
import com.example.demo.repository.ListaRepository;
import com.example.demo.repository.PuntosUsuarioRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.ValoracionRepository;

// H9.2 - Puntos de experiencia y niveles.
@Service
public class NivelService {

	private final PuntosUsuarioRepository puntosRepository;
	private final PerfilService perfilService;
	private final ValoracionRepository valoracionRepository;
	private final ResenaRepository resenaRepository;
	private final ListaRepository listaRepository;
	private final EstadoUsuarioObraRepository estadoRepository;

	public NivelService(PuntosUsuarioRepository puntosRepository, PerfilService perfilService,
			ValoracionRepository valoracionRepository, ResenaRepository resenaRepository,
			ListaRepository listaRepository, EstadoUsuarioObraRepository estadoRepository) {
		this.puntosRepository = puntosRepository;
		this.perfilService = perfilService;
		this.valoracionRepository = valoracionRepository;
		this.resenaRepository = resenaRepository;
		this.listaRepository = listaRepository;
		this.estadoRepository = estadoRepository;
	}

	// Puntos necesarios para ENTRAR en un nivel: 0, 100, 300, 600, 1000...
	public static long puntosParaNivel(int nivel) {
		return 50L * nivel * (nivel - 1);
	}

	public static int nivelPara(long puntos) {
		int nivel = 1;
		while (puntosParaNivel(nivel + 1) <= puntos) {
			nivel++;
		}
		return nivel;
	}

	// Concede los puntos de una acción. Devuelve true si eran nuevos (false si ya se habían dado).
	// Va en su propia transacción para que un fallo aquí nunca afecte a la acción del usuario.
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public boolean otorgar(Long usuarioId, AccionPuntos accion, String referencia) {
		if (usuarioId == null || referencia == null) {
			return false;
		}
		String clave = accion.name() + ":" + referencia;
		if (puntosRepository.existsByUsuarioIdAndClave(usuarioId, clave)) {
			return false;
		}
		puntosRepository.save(new PuntosUsuario(usuarioId, clave, accion.getPuntos()));
		return true;
	}

	// Nivel de cualquier usuario (el control de acceso se hace en SocialController).
	@Transactional(readOnly = true)
	public NivelResponse nivelDe(Long usuarioId) {
		long puntos = puntosRepository.totalPuntos(usuarioId);
		int nivel = nivelPara(puntos);
		long inicio = puntosParaNivel(nivel);
		long siguiente = puntosParaNivel(nivel + 1);
		int progreso = (int) ((puntos - inicio) * 100 / (siguiente - inicio));
		return new NivelResponse(nivel, puntos, inicio, siguiente, progreso);
	}

	// Mi nivel. Antes de calcularlo se "pone al día" con lo que ya hice (usuarios anteriores a este sprint).
	@Transactional
	public NivelResponse miNivel(String email) {
		Usuario usuario = perfilService.obtenerUsuarioPorEmail(email);
		sincronizar(usuario.getId());
		return nivelDe(usuario.getId());
	}

	// Recorre lo que el usuario ya hizo y concede los puntos que falten. Es idempotente.
	@Transactional
	public void sincronizar(Long usuarioId) {
		Set<String> existentes = puntosRepository.findByUsuarioId(usuarioId).stream().map(PuntosUsuario::getClave)
				.collect(Collectors.toCollection(HashSet::new));
		List<PuntosUsuario> nuevos = new ArrayList<>();

		for (Valoracion v : valoracionRepository.findByUsuarioId(usuarioId)) {
			anadir(nuevos, existentes, usuarioId, AccionPuntos.VALORACION, v.getObraId());
		}
		for (Resena r : resenaRepository.findByUsuarioId(usuarioId)) {
			anadir(nuevos, existentes, usuarioId, AccionPuntos.RESENA, r.getObraId());
		}
		for (Lista l : listaRepository.findByUsuarioId(usuarioId)) {
			anadir(nuevos, existentes, usuarioId, AccionPuntos.LISTA, l.getId());
		}
		for (EstadoUsuarioObra e : estadoRepository.findByUsuarioId(usuarioId)) {
			anadir(nuevos, existentes, usuarioId, AccionPuntos.ESTADO, e.getObraId());
			if (e.getEstado() == EstadoObra.COMPLETADA) {
				anadir(nuevos, existentes, usuarioId, AccionPuntos.COMPLETADA, e.getObraId());
			}
		}

		if (!nuevos.isEmpty()) {
			puntosRepository.saveAll(nuevos);
		}
	}

	private void anadir(List<PuntosUsuario> nuevos, Set<String> existentes, Long usuarioId, AccionPuntos accion,
			Long referencia) {
		if (referencia == null) {
			return;
		}
		String clave = accion.name() + ":" + referencia;
		if (existentes.add(clave)) {
			nuevos.add(new PuntosUsuario(usuarioId, clave, accion.getPuntos()));
		}
	}
}