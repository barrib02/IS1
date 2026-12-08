package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.entity.Notificacion;
import com.example.demo.repository.NotificacionRepository;

@ExtendWith(MockitoExtension.class)
class NotificacionServicePreferenciasTest {

	@Mock
	private NotificacionRepository notificacionRepository;
	@Mock
	private PerfilService perfilService;
	@Mock
	private PreferenciasNotificacionService preferencias;

	private NotificacionService service;

	@BeforeEach
	void preparar() {
		service = new NotificacionService(notificacionRepository, perfilService);
		// El campo se inyecta con @Autowired en la aplicación real.
		ReflectionTestUtils.setField(service, "preferencias", preferencias);
	}

	@Test
	void noCreaLaNotificacionSiLaCategoriaEstaDesactivada() {
		when(preferencias.permite(1L, "INSIGNIA")).thenReturn(false);

		assertNull(service.crear(1L, null, "INSIGNIA", "Has desbloqueado una insignia"));

		verify(notificacionRepository, never()).save(any(Notificacion.class));
	}

	@Test
	void creaLaNotificacionSiLaCategoriaEstaActivada() {
		when(preferencias.permite(1L, "INSIGNIA")).thenReturn(true);
		when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));

		assertNotNull(service.crear(1L, null, "INSIGNIA", "Has desbloqueado una insignia"));

		verify(notificacionRepository).save(any(Notificacion.class));
	}
}