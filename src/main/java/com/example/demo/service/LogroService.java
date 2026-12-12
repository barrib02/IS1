package com.example.demo.service;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.LogroResponse;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoUsuarioObra;
import com.example.demo.entity.LogroUsuario;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoLogro;
import com.example.demo.entity.TipoLogro.Metrica;
import com.example.demo.entity.TipoObra;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.ComentarioResenaRepository;
import com.example.demo.repository.EstadoUsuarioObraRepository;
import com.example.demo.repository.FavoritoRepository;
import com.example.demo.repository.InsigniaUsuarioRepository;
import com.example.demo.repository.ListaRepository;
import com.example.demo.repository.LogroUsuarioRepository;
import com.example.demo.repository.ObraRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.SeguimientoConsultasRepository;
import com.example.demo.repository.ValoracionRepository;

// H9.3 - Logros.
@Service
public class LogroService {

	public static final String TIPO_AVISO = "LOGRO";

	private final LogroUsuarioRepository logroRepository;
	private final ValoracionRepository valoracionRepository;
	private final ResenaRepository resenaRepository;
	private final EstadoUsuarioObraRepository estadoRepository;
	private final FavoritoRepository favoritoRepository;
	private final ListaRepository listaRepository;
	private final ComentarioResenaRepository comentarioRepository;
	private final SeguimientoConsultasRepository seguimientoRepository;
	private final InsigniaUsuarioRepository insigniaRepository;
	private final ObraRepository obraRepository;
	private final NivelService nivelService;
	private final NotificacionService notificacionService;
	private final PerfilService perfilService;

	public LogroService(LogroUsuarioRepository logroRepository, ValoracionRepository valoracionRepository,
			ResenaRepository resenaRepository, EstadoUsuarioObraRepository estadoRepository,
			FavoritoRepository favoritoRepository, ListaRepository listaRepository,
			ComentarioResenaRepository comentarioRepository, SeguimientoConsultasRepository seguimientoRepository,
			InsigniaUsuarioRepository insigniaRepository, ObraRepository obraRepository, NivelService nivelService,
			NotificacionService notificacionService, PerfilService perfilService) {
		this.logroRepository = logroRepository;
		this.valoracionRepository = valoracionRepository;
		this.resenaRepository = resenaRepository;
		this.estadoRepository = estadoRepository;
		this.favoritoRepository = favoritoRepository;
		this.listaRepository = listaRepository;
		this.comentarioRepository = comentarioRepository;
		this.seguimientoRepository = seguimientoRepository;
		this.insigniaRepository = insigniaRepository;
		this.obraRepository = obraRepository;
		this.nivelService = nivelService;
		this.notificacionService = notificacionService;
		this.perfilService = perfilService;
	}

	// Concede los logros nuevos (sin duplicarlos). Nunca rompe la acción que lo
	// llama.
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void evaluar(Long usuarioId) {
		try {
			evaluarYCalcular(usuarioId);
		} catch (RuntimeException e) {
			System.err.println("No se han podido evaluar los logros: " + e.getClass().getSimpleName());
		}
	}

	// Todos los logros, indicando cuáles tiene el usuario y cuánto le falta.
	@Transactional
	public List<LogroResponse> misLogros(String email) {
		Usuario usuario = perfilService.obtenerUsuarioPorEmail(email);
		nivelService.sincronizar(usuario.getId());
		Map<Metrica, Long> metricas = evaluarYCalcular(usuario.getId());

		Map<TipoLogro, LocalDateTime> fechas = logroRepository.findByUsuarioId(usuario.getId()).stream()
				.collect(Collectors.toMap(LogroUsuario::getLogro, LogroUsuario::getFecha));

		return java.util.Arrays.stream(TipoLogro.values()).map(t -> {
			long valor = Math.min(metricas.getOrDefault(t.getMetrica(), 0L), t.getMeta());
			return new LogroResponse(t.name(), t.getNombre(), t.getDescripcion(), t.getIcono(), fechas.containsKey(t),
					fechas.get(t), valor, t.getMeta());
		}).toList();
	}

	private Map<Metrica, Long> evaluarYCalcular(Long usuarioId) {
		Set<TipoLogro> conseguidos = logroRepository.findByUsuarioId(usuarioId).stream().map(LogroUsuario::getLogro)
				.collect(Collectors.toSet());
		Map<Metrica, Long> metricas = calcularMetricas(usuarioId);

		for (TipoLogro logro : TipoLogro.values()) {
			if (conseguidos.contains(logro)) {
				continue;
			}
			if (metricas.getOrDefault(logro.getMetrica(), 0L) >= logro.getMeta()) {
				logroRepository.save(new LogroUsuario(usuarioId, logro));
				notificacionService.crear(usuarioId, null, TIPO_AVISO,
						"Has conseguido el logro \"" + logro.getNombre() + "\".");
			}
		}
		return metricas;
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

		m.put(Metrica.LISTAS, (long) listaRepository.findByUsuarioId(usuarioId).size());
		m.put(Metrica.SEGUIDORES, seguimientoRepository.countBySeguidoId(usuarioId));
		m.put(Metrica.COMENTARIOS, comentarioRepository.countByUsuarioId(usuarioId));
		m.put(Metrica.FAVORITOS, (long) favoritoRepository.findByUsuarioIdOrderByTipoAscPosicionAsc(usuarioId).size());
		m.put(Metrica.INSIGNIAS, (long) insigniaRepository.findByUsuarioId(usuarioId).size());
		m.put(Metrica.NIVEL, (long) nivelService.nivelDe(usuarioId).nivel());
		return m;
	}

	private long contarTipo(List<EstadoUsuarioObra> completadas, Map<Long, Obra> obras, TipoObra tipo) {
		return completadas.stream().filter(e -> {
			Obra o = obras.get(e.getObraId());
			return o != null && o.getTipo() == tipo;
		}).count();
	}
}