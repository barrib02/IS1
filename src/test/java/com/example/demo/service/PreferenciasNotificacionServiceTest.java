package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.demo.dto.PreferenciasNotificacionDTO;
import com.example.demo.entity.PreferenciasNotificacion;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.PreferenciasNotificacionRepository;

@ExtendWith(MockitoExtension.class)
class PreferenciasNotificacionServiceTest {

	@Mock
	private PreferenciasNotificacionRepository repository;
	@Mock
	private PerfilService perfilService;

	private PreferenciasNotificacionService service;

	@BeforeEach
	void preparar() {
		service = new PreferenciasNotificacionService(repository, perfilService);
	}

	private Usuario usuario(Long id) {
		Usuario u = mock(Usuario.class);
		when(u.getId()).thenReturn(id);
		return u;
	}

	@Test
	void sinConfiguracionTodoEstaActivadoSalvoLosAvisosDelNavegador() {
		Usuario elUsuario = usuario(1L);
		when(perfilService.obtenerUsuarioPorEmail("a@a.com")).thenReturn(elUsuario);
		when(repository.findByUsuarioId(1L)).thenReturn(Optional.empty());

		PreferenciasNotificacionDTO dto = service.obtener("a@a.com");

		assertTrue(dto.comentarios());
		assertTrue(dto.insignias());
		assertFalse(dto.avisosNavegador());
	}

	@Test
	void permiteDevuelveTrueSiElUsuarioNoHaConfiguradoNada() {
		when(repository.findByUsuarioId(1L)).thenReturn(Optional.empty());

		assertTrue(service.permite(1L, "COMENTARIO_RESENA"));
	}

	@Test
	void permiteRespetaLaCategoriaDesactivada() {
		PreferenciasNotificacion p = new PreferenciasNotificacion(1L);
		p.setComentarios(false);
		when(repository.findByUsuarioId(1L)).thenReturn(Optional.of(p));

		assertFalse(service.permite(1L, "COMENTARIO_RESENA"));
		assertTrue(service.permite(1L, "LIKE_RESENA"));
	}

	@Test
	void permiteAgrupaLasSolicitudesYLasAceptadas() {
		PreferenciasNotificacion p = new PreferenciasNotificacion(1L);
		p.setSolicitudes(false);
		when(repository.findByUsuarioId(1L)).thenReturn(Optional.of(p));

		assertFalse(service.permite(1L, "SOLICITUD_SEGUIMIENTO"));
		assertFalse(service.permite(1L, "SOLICITUD_ACEPTADA"));
	}

	@Test
	void actualizarGuardaLasPreferenciasYLasDevuelve() {
		Usuario elUsuario = usuario(1L);
		when(perfilService.obtenerUsuarioPorEmail("a@a.com")).thenReturn(elUsuario);
		when(repository.findByUsuarioId(1L)).thenReturn(Optional.empty());
		when(repository.save(any(PreferenciasNotificacion.class))).thenAnswer(inv -> inv.getArgument(0));

		PreferenciasNotificacionDTO dto = service.actualizar("a@a.com",
				new PreferenciasNotificacionDTO(false, true, true, true, true, true, true));

		assertFalse(dto.comentarios());
		assertTrue(dto.avisosNavegador());
		verify(repository).save(any(PreferenciasNotificacion.class));
	}
}