package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.entity.Actividad;
import com.example.demo.event.ActividadRegistrada;
import com.example.demo.repository.ActividadRepository;
import com.example.demo.repository.ObraRepository;

/** Al registrar una actividad se publica el evento que usa el sistema de puntos y logros. */
class ActividadServiceEventosTest {

	private ActividadService service;
	private ApplicationEventPublisher publisher;

	@BeforeEach
	void preparar() {
		ActividadRepository repo = mock(ActividadRepository.class);
		when(repo.save(any(Actividad.class))).thenAnswer(i -> i.getArgument(0));
		service = new ActividadService(repo, mock(ObraRepository.class));
		publisher = mock(ApplicationEventPublisher.class);
		ReflectionTestUtils.setField(service, "publisher", publisher);
	}

	private ActividadRegistrada eventoPublicado() {
		ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
		verify(publisher).publishEvent(captor.capture());
		return (ActividadRegistrada) captor.getValue();
	}

	@Test
	void sinReferenciaExplicitaSeUsaElIdDeLaObra() {
		service.registrarActividad(1L, 10L, "VALORACION", "Ha valorado");

		ActividadRegistrada e = eventoPublicado();
		assertEquals(1L, e.usuarioId());
		assertEquals(10L, e.obraId());
		assertEquals("VALORACION", e.tipo());
		assertEquals("10", e.referencia());
	}

	@Test
	void sinObraYSinReferenciaLaReferenciaEsNula() {
		service.registrarActividad(1L, null, "LISTA", "Ha creado una lista");

		assertNull(eventoPublicado().referencia());
	}

	@Test
	void laReferenciaExplicitaTienePrioridad() {
		service.registrarActividad(1L, null, "LISTA", "Ha creado una lista", "42");

		assertEquals("42", eventoPublicado().referencia());
	}

	@Test
	void sinPublicadorLaActividadSeGuardaIgualmente() {
		ReflectionTestUtils.setField(service, "publisher", null);

		assertNotNull(service.registrarActividad(1L, 10L, "ESTADO", "Cambio"));
		verifyNoInteractions(publisher);
	}
}
