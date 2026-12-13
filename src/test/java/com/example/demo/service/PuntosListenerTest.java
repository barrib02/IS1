package com.example.demo.service;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.demo.entity.AccionPuntos;
import com.example.demo.entity.EstadoObra;
import com.example.demo.entity.EstadoUsuarioObra;
import com.example.demo.event.ActividadRegistrada;
import com.example.demo.repository.EstadoUsuarioObraRepository;

/**
 * Pruebas de PuntosListener: qué puntos se conceden según el tipo de actividad (H9.2)
 * y cuándo se comprueban los logros (H9.3).
 */
class PuntosListenerTest {

	private NivelService nivelService;
	private LogroService logroService;
	private EstadoUsuarioObraRepository estadoRepository;
	private PuntosListener listener;

	@BeforeEach
	void preparar() {
		nivelService = mock(NivelService.class);
		logroService = mock(LogroService.class);
		estadoRepository = mock(EstadoUsuarioObraRepository.class);
		listener = new PuntosListener(nivelService, logroService, estadoRepository);
	}

	@Test
	void unaValoracionDaPuntosYEvaluaLosLogros() {
		when(nivelService.otorgar(1L, AccionPuntos.VALORACION, "5")).thenReturn(true);

		listener.alRegistrarActividad(new ActividadRegistrada(1L, 5L, "VALORACION", "5"));

		verify(logroService).evaluar(1L);
	}

	@Test
	void unaResenaDaPuntos() {
		when(nivelService.otorgar(1L, AccionPuntos.RESENA, "5")).thenReturn(true);

		listener.alRegistrarActividad(new ActividadRegistrada(1L, 5L, "RESENA", "5"));

		verify(nivelService).otorgar(1L, AccionPuntos.RESENA, "5");
		verify(logroService).evaluar(1L);
	}

	@Test
	void crearUnaListaDaPuntos() {
		when(nivelService.otorgar(1L, AccionPuntos.LISTA, "7")).thenReturn(true);

		listener.alRegistrarActividad(new ActividadRegistrada(1L, null, "LISTA", "7"));

		verify(nivelService).otorgar(1L, AccionPuntos.LISTA, "7");
		verify(logroService).evaluar(1L);
	}

	@Test
	void siLosPuntosYaSeHabianDadoNoSeEvaluanLosLogros() {
		when(nivelService.otorgar(anyLong(), any(), anyString())).thenReturn(false);

		listener.alRegistrarActividad(new ActividadRegistrada(1L, 5L, "VALORACION", "5"));

		verify(logroService, never()).evaluar(anyLong());
	}

	@Test
	void cambiarElEstadoSinCompletarSoloDaLosPuntosDeEstado() {
		when(nivelService.otorgar(1L, AccionPuntos.ESTADO, "5")).thenReturn(true);
		when(estadoRepository.findByUsuarioIdAndObraId(1L, 5L))
				.thenReturn(Optional.of(new EstadoUsuarioObra(1L, 5L, EstadoObra.EN_CURSO)));

		listener.alRegistrarActividad(new ActividadRegistrada(1L, 5L, "ESTADO", "5"));

		verify(nivelService, never()).otorgar(anyLong(), eq(AccionPuntos.COMPLETADA), anyString());
		verify(logroService).evaluar(1L);
	}

	@Test
	void completarUnaObraDaLosPuntosDeEstadoYLosDeCompletada() {
		when(nivelService.otorgar(1L, AccionPuntos.ESTADO, "5")).thenReturn(true);
		when(nivelService.otorgar(1L, AccionPuntos.COMPLETADA, "5")).thenReturn(true);
		when(estadoRepository.findByUsuarioIdAndObraId(1L, 5L))
				.thenReturn(Optional.of(new EstadoUsuarioObra(1L, 5L, EstadoObra.COMPLETADA)));

		listener.alRegistrarActividad(new ActividadRegistrada(1L, 5L, "ESTADO", "5"));

		verify(nivelService).otorgar(1L, AccionPuntos.ESTADO, "5");
		verify(nivelService).otorgar(1L, AccionPuntos.COMPLETADA, "5");
		verify(logroService).evaluar(1L);
	}

	@Test
	void siSoloEsNuevaLaCompletadaTambienSeEvaluan() {
		when(nivelService.otorgar(1L, AccionPuntos.ESTADO, "5")).thenReturn(false);
		when(nivelService.otorgar(1L, AccionPuntos.COMPLETADA, "5")).thenReturn(true);
		when(estadoRepository.findByUsuarioIdAndObraId(1L, 5L))
				.thenReturn(Optional.of(new EstadoUsuarioObra(1L, 5L, EstadoObra.COMPLETADA)));

		listener.alRegistrarActividad(new ActividadRegistrada(1L, 5L, "ESTADO", "5"));

		verify(logroService).evaluar(1L);
	}

	@Test
	void unEstadoSinObraNoCuentaComoCompletada() {
		when(nivelService.otorgar(1L, AccionPuntos.ESTADO, "x")).thenReturn(false);

		listener.alRegistrarActividad(new ActividadRegistrada(1L, null, "ESTADO", "x"));

		verifyNoInteractions(estadoRepository);
	}

	@Test
	void unEstadoSinRegistroNoCuentaComoCompletada() {
		when(nivelService.otorgar(1L, AccionPuntos.ESTADO, "5")).thenReturn(false);
		when(estadoRepository.findByUsuarioIdAndObraId(1L, 5L)).thenReturn(Optional.empty());

		listener.alRegistrarActividad(new ActividadRegistrada(1L, 5L, "ESTADO", "5"));

		verify(nivelService, never()).otorgar(anyLong(), eq(AccionPuntos.COMPLETADA), anyString());
	}

	@Test
	void lasActividadesQueNoDanPuntosSeIgnoran() {
		listener.alRegistrarActividad(new ActividadRegistrada(1L, 5L, "PROGRESO", "5"));

		verifyNoInteractions(nivelService, logroService);
	}

	@Test
	void sinUsuarioOSinTipoNoHaceNada() {
		listener.alRegistrarActividad(new ActividadRegistrada(null, 5L, "VALORACION", "5"));
		listener.alRegistrarActividad(new ActividadRegistrada(1L, 5L, null, "5"));

		verifyNoInteractions(nivelService, logroService);
	}

	@Test
	void unFalloAlDarPuntosNoSePropagaALaAccionDelUsuario() {
		when(nivelService.otorgar(anyLong(), any(), anyString())).thenThrow(new IllegalStateException("BD caída"));

		org.junit.jupiter.api.Assertions.assertDoesNotThrow(
				() -> listener.alRegistrarActividad(new ActividadRegistrada(1L, 5L, "VALORACION", "5")));

		verify(logroService, never()).evaluar(anyLong());
	}
}
