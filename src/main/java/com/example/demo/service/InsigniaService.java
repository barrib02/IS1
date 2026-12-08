package com.example.demo.service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.InsigniaResponse;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoUsuarioObra;
import com.example.demo.entity.InsigniaUsuario;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoInsignia;
import com.example.demo.entity.TipoInsignia.Metrica;
import com.example.demo.entity.TipoObra;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.ComentarioResenaRepository;
import com.example.demo.repository.EstadoUsuarioObraRepository;
import com.example.demo.repository.FavoritoRepository;
import com.example.demo.repository.InsigniaUsuarioRepository;
import com.example.demo.repository.ListaRepository;
import com.example.demo.repository.ObraRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.SeguimientoConsultasRepository;
import com.example.demo.repository.ValoracionRepository;
import java.util.Comparator;
@Service
public class InsigniaService {

	public static final String TIPO_AVISO = "INSIGNIA";

	private final InsigniaUsuarioRepository insigniaRepository;
	private final ValoracionRepository valoracionRepository;
	private final ResenaRepository resenaRepository;
	private final EstadoUsuarioObraRepository estadoRepository;
	private final FavoritoRepository favoritoRepository;
	private final ListaRepository listaRepository;
	private final ComentarioResenaRepository comentarioRepository;
	private final SeguimientoConsultasRepository seguimientoRepository;
	private final ObraRepository obraRepository;
	private final NotificacionService notificacionService;
	private final PerfilService perfilService;

	public InsigniaService(InsigniaUsuarioRepository insigniaRepository, ValoracionRepository valoracionRepository,
			ResenaRepository resenaRepository, EstadoUsuarioObraRepository estadoRepository,
			FavoritoRepository favoritoRepository, ListaRepository listaRepository,
			ComentarioResenaRepository comentarioRepository, SeguimientoConsultasRepository seguimientoRepository,
			ObraRepository obraRepository, NotificacionService notificacionService, PerfilService perfilService) {
		this.insigniaRepository = insigniaRepository;
		this.valoracionRepository = valoracionRepository;
		this.resenaRepository = resenaRepository;
		this.estadoRepository = estadoRepository;
		this.favoritoRepository = favoritoRepository;
		this.listaRepository = listaRepository;
		this.comentarioRepository = comentarioRepository;
		this.seguimientoRepository = seguimientoRepository;
		this.obraRepository = obraRepository;
		this.notificacionService = notificacionService;
		this.perfilService = perfilService;
	}

	// Comprueba los requisitos y concede las insignias nuevas (sin duplicarlas).
	@Transactional
	public void evaluar(Long usuarioId) {
		try {
			Set<TipoInsignia> conseguidas = insigniaRepository.findByUsuarioId(usuarioId).stream()
					.map(InsigniaUsuario::getInsignia).collect(Collectors.toSet());
			if (conseguidas.size() >= TipoInsignia.values().length) {
				return;
			}
			Map<Metrica, Long> metricas = calcularMetricas(usuarioId);
			for (TipoInsignia insignia : TipoInsignia.values()) {
				if (conseguidas.contains(insignia)) {
					continue;
				}
				if (metricas.getOrDefault(insignia.getMetrica(), 0L) >= insignia.getMeta()) {
					insigniaRepository.save(new InsigniaUsuario(usuarioId, insignia));
					notificacionService.crear(usuarioId, null, TIPO_AVISO,
							"Has desbloqueado la insignia \"" + insignia.getNombre() + "\".");
				}
			}
		} catch (RuntimeException e) {
			System.err.println("No se han podido evaluar las insignias: " + e.getClass().getSimpleName());
		}
	}

	// Todas las insignias, indicando cuáles tiene el usuario (para el perfil).
	@Transactional
	public List<InsigniaResponse> misInsignias(String email) {
		Usuario usuario = perfilService.obtenerUsuarioPorEmail(email);
		evaluar(usuario.getId());
		Map<TipoInsignia, LocalDateTime> fechas = insigniaRepository.findByUsuarioId(usuario.getId()).stream()
				.collect(Collectors.toMap(InsigniaUsuario::getInsignia, InsigniaUsuario::getFecha));
		return Arrays.stream(TipoInsignia.values()).map(t -> new InsigniaResponse(t.name(), t.getNombre(),
				t.getDescripcion(), t.getIcono(), fechas.containsKey(t), fechas.get(t))).toList();
	}
	
	// Solo las insignias conseguidas por un usuario (para ver el perfil de otros).
	@Transactional(readOnly = true)
	public List<InsigniaResponse> insigniasDeUsuario(Long usuarioId) {
		return insigniaRepository.findByUsuarioId(usuarioId).stream()
				.sorted(Comparator.comparing(InsigniaUsuario::getFecha))
				.map(i -> new InsigniaResponse(i.getInsignia().name(), i.getInsignia().getNombre(),
						i.getInsignia().getDescripcion(), i.getInsignia().getIcono(), true, i.getFecha()))
				.toList();
	}

	private Map<Metrica, Long> calcularMetricas(Long usuarioId) {
		Map<Metrica, Long> m = new EnumMap<>(Metrica.class);
		m.put(Metrica.VALORACIONES, (long) valoracionRepository.findByUsuarioId(usuarioId).size());
		m.put(Metrica.RESENAS, (long) resenaRepository.findByUsuarioId(usuarioId).size());

		List<EstadoUsuarioObra> completadas = estadoRepository.findByUsuarioId(usuarioId).stream()
				.filter(e -> e.getEstado() == EstadoObra.COMPLETADA).toList();
		m.put(Metrica.COMPLETADAS, (long) completadas.size());

		Map<Long, Obra> obras = obraRepository
				.findAllById(completadas.stream().map(EstadoUsuarioObra::getObraId).toList()).stream()
				.collect(Collectors.toMap(Obra::getId, o -> o));
		m.put(Metrica.LIBROS, contarTipo(completadas, obras, TipoObra.LIBRO));
		m.put(Metrica.PELICULAS, contarTipo(completadas, obras, TipoObra.PELICULA));
		m.put(Metrica.SERIES, contarTipo(completadas, obras, TipoObra.SERIE));
		m.put(Metrica.VIDEOJUEGOS, contarTipo(completadas, obras, TipoObra.VIDEOJUEGO));

		m.put(Metrica.FAVORITOS, (long) favoritoRepository.findByUsuarioIdOrderByTipoAscPosicionAsc(usuarioId).size());
		m.put(Metrica.LISTAS, (long) listaRepository.findByUsuarioId(usuarioId).size());
		m.put(Metrica.COMENTARIOS, comentarioRepository.countByUsuarioId(usuarioId));
		m.put(Metrica.SEGUIDOS, seguimientoRepository.countBySeguidorId(usuarioId));
		return m;
	}

	private long contarTipo(List<EstadoUsuarioObra> completadas, Map<Long, Obra> obras, TipoObra tipo) {
		return completadas.stream().filter(e -> {
			Obra o = obras.get(e.getObraId());
			return o != null && o.getTipo() == tipo;
		}).count();
	}
}