package com.example.demo.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.ReporteRequest;
import com.example.demo.dto.ReporteResponse;
import com.example.demo.entity.ComentarioResena;
import com.example.demo.entity.EstadoReporte;
import com.example.demo.entity.MotivoReporte;
import com.example.demo.entity.Reporte;
import com.example.demo.entity.Resena;
import com.example.demo.entity.TipoContenido;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.ComentarioResenaRepository;
import com.example.demo.repository.ReporteRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.UsuarioRepository;

@Service
public class ReporteService {

    private static final int MAX_DETALLE = 500;

    private final ReporteRepository reporteRepository;
    private final PerfilService perfilService;
    private final UsuarioRepository usuarioRepository;
    private final ResenaRepository resenaRepository;
    private final ComentarioResenaRepository comentarioRepository;
    private final NotificacionService notificacionService;

    // Resumen del contenido reportado, sea reseña o comentario.
    private record Contenido(Long autorId, Long obraId, String texto) { }

    public ReporteService(ReporteRepository reporteRepository, PerfilService perfilService,
            UsuarioRepository usuarioRepository, ResenaRepository resenaRepository,
            ComentarioResenaRepository comentarioRepository, NotificacionService notificacionService) {
        this.reporteRepository = reporteRepository;
        this.perfilService = perfilService;
        this.usuarioRepository = usuarioRepository;
        this.resenaRepository = resenaRepository;
        this.comentarioRepository = comentarioRepository;
        this.notificacionService = notificacionService;
    }

    // ---------- Crear un reporte (cualquier usuario con sesión) ----------
    @Transactional
    public ReporteResponse crear(String email, ReporteRequest request) {

        Usuario yo = perfilService.obtenerUsuarioPorEmail(email);

        // Validamos los textos del formulario y los convertimos a enum.
        TipoContenido tipo = parsear(TipoContenido.class, request.tipoContenido(),
                "El tipo de contenido no es válido");
        MotivoReporte motivo = parsear(MotivoReporte.class, request.motivo(),
                "Elige un motivo para el reporte");

        if (request.contenidoId() == null) {
            throw new IllegalArgumentException("Falta indicar el contenido");
        }

        // Comprobamos que el contenido existe (lanza NoSuchElementException → 404).
        Contenido contenido = cargarContenido(tipo, request.contenidoId());

        // Reglas de negocio.
        if (yo.getId().equals(contenido.autorId())) {
            throw new IllegalArgumentException("No puedes reportar tu propio contenido");
        }
        if (reporteRepository.existsByReportanteIdAndTipoContenidoAndContenidoId(
                yo.getId(), tipo, request.contenidoId())) {
            throw new IllegalArgumentException("Ya has reportado este contenido");
        }

        String detalle = request.detalle() == null ? null : request.detalle().trim();
        if (detalle != null && detalle.length() > MAX_DETALLE) {
            throw new IllegalArgumentException("El detalle no puede superar los " + MAX_DETALLE + " caracteres");
        }

        Reporte guardado = reporteRepository.save(
                new Reporte(yo.getId(), tipo, request.contenidoId(), motivo,
                        (detalle == null || detalle.isEmpty()) ? null : detalle));

        return aDto(guardado);
    }

    // ---------- Listar reportes (solo moderadores) ----------
    @Transactional(readOnly = true)
    public List<ReporteResponse> listar(String email, EstadoReporte estado) {
        exigirModerador(email);
        return reporteRepository.findByEstadoOrderByFechaAsc(estado).stream().map(this::aDto).toList();
    }

    // ---------- Eliminar el contenido reportado (solo moderadores) ----------
    @Transactional
    public ReporteResponse eliminarContenido(String email, Long reporteId, String nota) {

        Usuario moderador = exigirModerador(email);
        Reporte reporte = buscar(reporteId);
        exigirPendiente(reporte);

        // Guardamos los datos del autor ANTES de borrar, para poder avisarle.
        Contenido contenido = cargarContenidoOrNull(reporte.getTipoContenido(), reporte.getContenidoId());

        // Borramos el contenido. Si es una reseña, también sus comentarios.
        switch (reporte.getTipoContenido()) {
            case RESENA -> {
                comentarioRepository.deleteByResenaId(reporte.getContenidoId());
                resenaRepository.deleteById(reporte.getContenidoId());
            }
            case COMENTARIO -> comentarioRepository.deleteById(reporte.getContenidoId());
        }

        // Cerramos este reporte y todos los demás pendientes sobre el mismo contenido.
        for (Reporte otro : reporteRepository.findByTipoContenidoAndContenidoIdAndEstado(
                reporte.getTipoContenido(), reporte.getContenidoId(), EstadoReporte.PENDIENTE)) {
            cerrar(otro, moderador, EstadoReporte.RESUELTO, nota);
        }

        // Avisamos al autor de que su contenido se ha eliminado.
        if (contenido != null && contenido.autorId() != null) {
            notificacionService.crear(contenido.autorId(), contenido.obraId(), "CONTENIDO_ELIMINADO",
                    "Un moderador ha eliminado tu "
                    + (reporte.getTipoContenido() == TipoContenido.RESENA ? "reseña" : "comentario")
                    + " por incumplir las normas.");
        }

        return aDto(buscar(reporteId));
    }

    // ---------- Descartar el reporte (el contenido se queda) ----------
    @Transactional
    public ReporteResponse descartar(String email, Long reporteId, String nota) {

        Usuario moderador = exigirModerador(email);
        Reporte reporte = buscar(reporteId);
        exigirPendiente(reporte);

        cerrar(reporte, moderador, EstadoReporte.DESCARTADO, nota);
        return aDto(reporte);
    }

    // =====================  AUXILIARES  =====================

    // Marca un reporte como revisado y guarda quién y cuándo.
    private void cerrar(Reporte r, Usuario moderador, EstadoReporte estado, String nota) {
        r.setEstado(estado);
        r.setRevisadoPorId(moderador.getId());
        r.setFechaRevision(LocalDateTime.now());
        r.setNotaModerador(nota == null || nota.isBlank() ? null : nota.trim());
        reporteRepository.save(r);
    }

    private Usuario exigirModerador(String email) {
        if (!perfilService.esModerador(email)) {
            throw new SecurityException("Solo los moderadores pueden realizar esta acción");
        }
        return perfilService.obtenerUsuarioPorEmail(email);
    }

    private void exigirPendiente(Reporte r) {
        if (r.getEstado() != EstadoReporte.PENDIENTE) {
            throw new IllegalArgumentException("Este reporte ya ha sido revisado");
        }
    }

    private Reporte buscar(Long id) {
        return reporteRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Reporte no encontrado"));
    }

    // Convierte texto en enum con un mensaje de error claro.
    private <E extends Enum<E>> E parsear(Class<E> clase, String texto, String error) {
        if (texto == null || texto.isBlank()) { throw new IllegalArgumentException(error); }
        try {
            return Enum.valueOf(clase, texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(error);
        }
    }

    // Busca el contenido reportado (reseña o comentario).
    private Contenido cargarContenido(TipoContenido tipo, Long id) {
        return switch (tipo) {
            case RESENA -> {
                Resena r = resenaRepository.findById(id)
                        .orElseThrow(() -> new NoSuchElementException("La reseña no existe"));
                yield new Contenido(r.getUsuarioId(), r.getObraId(), r.getTexto());
            }
            case COMENTARIO -> {
                ComentarioResena c = comentarioRepository.findById(id)
                        .orElseThrow(() -> new NoSuchElementException("El comentario no existe"));
                // Un comentario no guarda la obra: la sacamos de su reseña.
                Long obraId = resenaRepository.findById(c.getResenaId())
                        .map(Resena::getObraId).orElse(null);
                yield new Contenido(c.getUsuarioId(), obraId, c.getTexto());
            }
        };
    }

    // Igual, pero devuelve null si el contenido ya no existe.
    private Contenido cargarContenidoOrNull(TipoContenido tipo, Long id) {
        try { return cargarContenido(tipo, id); }
        catch (NoSuchElementException e) { return null; }
    }

    // Construye lo que ve el moderador.
    private ReporteResponse aDto(Reporte r) {
        Contenido c = cargarContenidoOrNull(r.getTipoContenido(), r.getContenidoId());

        String reportadoPor = usuarioRepository.findById(r.getReportanteId())
                .map(Usuario::getNombre).orElse("Usuario eliminado");
        String autor = (c == null) ? "—" : usuarioRepository.findById(c.autorId())
                .map(Usuario::getNombre).orElse("Usuario eliminado");

        return new ReporteResponse(r.getId(), r.getTipoContenido().name(), r.getContenidoId(),
                c == null ? null : c.obraId(), r.getMotivo().name(), r.getDetalle(),
                r.getEstado().name(), reportadoPor, autor,
                c == null ? "[Contenido eliminado]" : c.texto(), r.getFecha(), r.getNotaModerador());
    }
}