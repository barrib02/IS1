package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.demo.dto.InsigniaResponse;
import com.example.demo.entity.InsigniaUsuario;
import com.example.demo.entity.TipoInsignia;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.ComentarioResenaRepository;
import com.example.demo.repository.EstadoUsuarioObraRepository;
import com.example.demo.repository.FavoritoRepository;
import com.example.demo.repository.InsigniaUsuarioRepository;
import com.example.demo.repository.ListaRepository;
import com.example.demo.repository.ObraRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.SeguimientoConsultasRepository;
import com.example.demo.repository.ValoracionRepository;

@ExtendWith(MockitoExtension.class)
class InsigniaServiceTest {

	@Mock
	private InsigniaUsuarioRepository insigniaRepository;
	@Mock
	private ValoracionRepository valoracionRepository;
	@Mock
	private ResenaRepository resenaRepository;
	@Mock
	private EstadoUsuarioObraRepository estadoRepository;
	@Mock
	private FavoritoRepository favoritoRepository;
	@Mock
	private ListaRepository listaRepository;
	@Mock
	private ComentarioResenaRepository comentarioRepository;
	@Mock
	private SeguimientoConsultasRepository seguimientoRepository;
	@Mock
	private ObraRepository obraRepository;
	@Mock
	private NotificacionService notificacionService;
	@Mock
	private PerfilService perfilService;

	private InsigniaService service;

	@BeforeEach
	void preparar() {
		service = new InsigniaService(insigniaRepository, valoracionRepository, resenaRepository,
				estadoRepository, favoritoRepository, listaRepository, comentarioRepository,
				seguimientoRepository, obraRepository, notificacionService, perfilService);
	}

	@Test
	void concedeLaInsigniaCuandoSeCumpleElRequisitoYNotifica() {
		when(valoracionRepository.findByUsuarioId(1L)).thenReturn(List.of(new Valoracion(1L, 10L, 5, 1L)));

		service.evaluar(1L);

		verify(insigniaRepository).save(any(InsigniaUsuario.class));
		verify(notificacionService).crear(eq(1L), isNull(), eq("INSIGNIA"), contains("Primera valoración"));
	}

	@Test
	void noDuplicaUnaInsigniaYaConseguida() {
		when(insigniaRepository.findByUsuarioId(1L))
				.thenReturn(List.of(new InsigniaUsuario(1L, TipoInsignia.PRIMERA_VALORACION)));
		when(valoracionRepository.findByUsuarioId(1L)).thenReturn(List.of(new Valoracion(1L, 10L, 5, 1L)));

		service.evaluar(1L);

		verify(insigniaRepository, never()).save(any(InsigniaUsuario.class));
	}

	@Test
	void noConcedeNadaSiNoSeCumpleNingunRequisito() {
		service.evaluar(1L);

		verify(insigniaRepository, never()).save(any(InsigniaUsuario.class));
	}

	@Test
	void misInsigniasDevuelveTodasIndicandoCuantasHaConseguido() {
		Usuario usuario = mock(Usuario.class);
		when(usuario.getId()).thenReturn(1L);
		when(perfilService.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario);
		when(insigniaRepository.findByUsuarioId(1L))
				.thenReturn(List.of(new InsigniaUsuario(1L, TipoInsignia.PRIMERA_VALORACION)));

		List<InsigniaResponse> lista = service.misInsignias("a@a.com");

		assertEquals(TipoInsignia.values().length, lista.size());
		assertEquals(1, lista.stream().filter(InsigniaResponse::conseguida).count());
	}

	@Test
	void insigniasDeUsuarioSoloDevuelveLasConseguidas() {
		when(insigniaRepository.findByUsuarioId(2L))
				.thenReturn(List.of(new InsigniaUsuario(2L, TipoInsignia.ORGANIZADO)));

		List<InsigniaResponse> lista = service.insigniasDeUsuario(2L);

		assertEquals(1, lista.size());
		assertEquals("ORGANIZADO", lista.get(0).codigo());
	}
}