package com.example.demo.service;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.LogroResponse;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoUsuarioObra;
import com.example.demo.entity.Lista;
import com.example.demo.entity.LogroUsuario;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoLogro;
import com.example.demo.entity.TipoLogro.Metrica;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.EstadoUsuarioObraRepository;
import com.example.demo.repository.InsigniaUsuarioRepository;
import com.example.demo.repository.LikeValoracionRepository;
import com.example.demo.repository.ListaObraRepository;
import com.example.demo.repository.ListaRepository;
import com.example.demo.repository.LogroUsuarioRepository;
import com.example.demo.repository.ObraRepository;
import com.example.demo.repository.SeguimientoConsultasRepository;
import com.example.demo.repository.ValoracionRepository;

// H9.3 - Logros.
@Service
public class LogroService {

	public static final String TIPO_AVISO = "LOGRO";

	private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(LogroService.class);

	private final LogroUsuarioRepository logroRepository;
	private final ValoracionRepository valoracionRepository;
	private final EstadoUsuarioObraRepository estadoRepository;
	private final ListaRepository listaRepository;
	private final ListaObraRepository listaObraRepository;
	private final LikeValoracionRepository likeRepository;
	private final SeguimientoConsultasRepository seguimientoRepository;
	private final InsigniaUsuarioRepository insigniaRepository;
	private final ObraRepository obraRepository;
	private final NivelService nivelService;
	private final NotificacionService notificacionService;
	private final PerfilService perfilService;

	public LogroService(LogroUsuarioRepository logroRepository, ValoracionRepository valoracionRepository,
			EstadoUsuarioObraRepository estadoRepository, ListaRepository listaRepository,
			ListaObraRepository listaObraRepository, LikeValoracionRepository likeRepository,
			SeguimientoConsultasRepository seguimientoRepository, InsigniaUsuarioRepository insigniaRepository,
			ObraRepository obraRepository, NivelService nivelService, NotificacionService notificacionService,
			PerfilService perfilService) {
		this.logroRepository = logroRepository;
		this.valoracionRepository = valoracionRepository;
		this.estadoRepository = estadoRepository;
		this.listaRepository = listaRepository;
		this.listaObraRepository = listaObraRepository;
		this.likeRepository = likeRepository;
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
			LOG.warn("No se han podido evaluar los logros del usuario {}", usuarioId, e);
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
				if (logroRepository.insertarSiNoExiste(usuarioId, logro.name()) > 0) {
					notificacionService.crear(usuarioId, null, TIPO_AVISO,
							"Has conseguido el logro \"" + logro.getNombre() + "\".");
				}
			}
		}
		return metricas;
	}

	private Map<Metrica, Long> calcularMetricas(Long usuarioId) {
		Map<Metrica, Long> m = new EnumMap<>(Metrica.class);

		// Variedad de notas: cuántas puntuaciones distintas ha usado.
		m.put(Metrica.NOTAS_DISTINTAS, valoracionRepository.findByUsuarioId(usuarioId).stream()
				.map(Valoracion::getPuntuacion).filter(Objects::nonNull).distinct().count());

		// Obras completadas: tipos distintos y meses distintos en los que ha completado algo.
		List<EstadoUsuarioObra> completadas = estadoRepository.findByUsuarioId(usuarioId).stream()
				.filter(e -> e.getEstado() == EstadoObra.COMPLETADA).toList();
		Map<Long, Obra> obras = obraRepository
				.findAllById(completadas.stream().map(EstadoUsuarioObra::getObraId).toList()).stream()
				.collect(Collectors.toMap(Obra::getId, o -> o));
		m.put(Metrica.TIPOS_COMPLETADOS, completadas.stream().map(e -> obras.get(e.getObraId()))
				.filter(o -> o != null && o.getTipo() != null).map(Obra::getTipo).distinct().count());
		m.put(Metrica.MESES_ACTIVOS, completadas.stream().map(EstadoUsuarioObra::getFechaCompletada)
				.filter(Objects::nonNull).map(YearMonth::from).distinct().count());

		// Aportación a la comunidad: obras propias que han sido validadas.
		m.put(Metrica.OBRAS_APORTADAS,
				obraRepository.findByAutorIdOrderByIdDesc(usuarioId).stream().filter(Obra::isValidada).count());

		// Listas: cuántas son públicas y cuántas obras guardan en total.
		List<Lista> listas = listaRepository.findByUsuarioId(usuarioId);
		m.put(Metrica.LISTAS_PUBLICAS, listas.stream().filter(Lista::isPublica).count());
		m.put(Metrica.OBRAS_EN_LISTAS, listas.stream().mapToLong(l -> listaObraRepository.countByListaId(l.getId())).sum());

		// Reconocimiento de otros usuarios.
		m.put(Metrica.LIKES_RECIBIDOS, likeRepository.contarRecibidosPorUsuario(usuarioId));
		m.put(Metrica.SEGUIDORES, seguimientoRepository.countBySeguidoId(usuarioId));

		// Progreso dentro de la plataforma.
		m.put(Metrica.NIVEL, (long) nivelService.nivelDe(usuarioId).nivel());
		m.put(Metrica.INSIGNIAS, (long) insigniaRepository.findByUsuarioId(usuarioId).size());
		return m;
	}
}
