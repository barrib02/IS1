package com.example.demo.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.example.demo.entity.AccionPuntos;
import com.example.demo.entity.EstadoObra;
import com.example.demo.event.ActividadRegistrada;
import com.example.demo.repository.EstadoUsuarioObraRepository;

// Escucha cada actividad registrada, concede los puntos y comprueba los logros.
// Se ejecuta DESPUÉS de confirmar la acción del usuario: si algo falla aquí, la acción no se pierde.
@Component
public class PuntosListener {

	private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(PuntosListener.class);

	private final NivelService nivelService;
	private final LogroService logroService;
	private final EstadoUsuarioObraRepository estadoRepository;

	public PuntosListener(NivelService nivelService, LogroService logroService,
			EstadoUsuarioObraRepository estadoRepository) {
		this.nivelService = nivelService;
		this.logroService = logroService;
		this.estadoRepository = estadoRepository;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	public void alRegistrarActividad(ActividadRegistrada e) {
		if (e.usuarioId() == null || e.tipo() == null) {
			return;
		}
		try {
			boolean hayPuntosNuevos = switch (e.tipo()) {
			case "VALORACION" -> nivelService.otorgar(e.usuarioId(), AccionPuntos.VALORACION, e.referencia());
			case "RESENA" -> nivelService.otorgar(e.usuarioId(), AccionPuntos.RESENA, e.referencia());
			case "LISTA" -> nivelService.otorgar(e.usuarioId(), AccionPuntos.LISTA, e.referencia());
			case "ESTADO" -> otorgarPorEstado(e);
			default -> false;
			};

			if (hayPuntosNuevos) {
				logroService.evaluar(e.usuarioId());
			}
		} catch (RuntimeException error) {
			LOG.warn("No se han podido conceder los puntos al usuario {}", e.usuarioId(), error);
		}
	}

	private boolean otorgarPorEstado(ActividadRegistrada e) {
		boolean cambio = nivelService.otorgar(e.usuarioId(), AccionPuntos.ESTADO, e.referencia());

		boolean completada = e.obraId() != null && estadoRepository.findByUsuarioIdAndObraId(e.usuarioId(), e.obraId())
				.map(estado -> estado.getEstado() == EstadoObra.COMPLETADA).orElse(false);

		if (completada) {
			cambio |= nivelService.otorgar(e.usuarioId(), AccionPuntos.COMPLETADA, e.referencia());
		}
		return cambio;
	}
}