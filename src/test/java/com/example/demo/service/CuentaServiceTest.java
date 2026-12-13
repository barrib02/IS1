package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.demo.entity.Lista;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.ActividadRepository;
import com.example.demo.repository.EstadoUsuarioObraRepository;
import com.example.demo.repository.FavoritoRepository;
import com.example.demo.repository.InsigniaUsuarioRepository;
import com.example.demo.repository.ListaObraRepository;
import com.example.demo.repository.ListaRepository;
import com.example.demo.repository.LogroUsuarioRepository;
import com.example.demo.repository.NotificacionRepository;
import com.example.demo.repository.ObraRepository;
import com.example.demo.repository.PreferenciasNotificacionRepository;
import com.example.demo.repository.PuntosUsuarioRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.repository.ValoracionRepository;

/**
 * Pruebas unitarias de CuentaService (H4.7: eliminar el perfil).
 *
 * Caja negra: con la contraseña correcta la cuenta y todos sus datos desaparecen;
 * con una contraseña incorrecta no se borra nada.
 * Caja blanca: contraseña nula, contraseña incorrecta y borrado de las listas con sus obras.
 */
class CuentaServiceTest {

	private PerfilService perfilService;
	private UsuarioRepository usuarioRepository;
	private BCryptPasswordEncoder encoder;
	private FavoritoRepository favoritoRepository;
	private ListaRepository listaRepository;
	private ListaObraRepository listaObraRepository;
	private ValoracionRepository valoracionRepository;
	private ResenaRepository resenaRepository;
	private ActividadRepository actividadRepository;
	private EstadoUsuarioObraRepository estadoRepository;
	private NotificacionRepository notificacionRepository;
	private ObraRepository obraRepository;
	private InsigniaUsuarioRepository insigniaRepository;
	private PreferenciasNotificacionRepository preferenciasRepository;
	private PuntosUsuarioRepository puntosRepository;
	private LogroUsuarioRepository logroRepository;

	private CuentaService service;
	private Usuario usuario;

	@BeforeEach
	void preparar() {
		perfilService = mock(PerfilService.class);
		usuarioRepository = mock(UsuarioRepository.class);
		encoder = mock(BCryptPasswordEncoder.class);
		favoritoRepository = mock(FavoritoRepository.class);
		listaRepository = mock(ListaRepository.class);
		listaObraRepository = mock(ListaObraRepository.class);
		valoracionRepository = mock(ValoracionRepository.class);
		resenaRepository = mock(ResenaRepository.class);
		actividadRepository = mock(ActividadRepository.class);
		estadoRepository = mock(EstadoUsuarioObraRepository.class);
		notificacionRepository = mock(NotificacionRepository.class);
		obraRepository = mock(ObraRepository.class);
		insigniaRepository = mock(InsigniaUsuarioRepository.class);
		preferenciasRepository = mock(PreferenciasNotificacionRepository.class);
		puntosRepository = mock(PuntosUsuarioRepository.class);
		logroRepository = mock(LogroUsuarioRepository.class);

		service = new CuentaService(perfilService, usuarioRepository, encoder, favoritoRepository, listaRepository,
				listaObraRepository, valoracionRepository, resenaRepository, actividadRepository, estadoRepository,
				notificacionRepository, obraRepository);

		// Estos dos repositorios se inyectan con @Autowired en un campo.
		ReflectionTestUtils.setField(service, "insigniaRepository", insigniaRepository);
		ReflectionTestUtils.setField(service, "preferenciasRepository", preferenciasRepository);
		ReflectionTestUtils.setField(service, "puntosRepository", puntosRepository);
		ReflectionTestUtils.setField(service, "logroRepository", logroRepository);

		usuario = mock(Usuario.class);
		when(usuario.getId()).thenReturn(1L);
		when(usuario.getPassword()).thenReturn("hash");
		when(perfilService.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario);
	}

	@Test
	void conLaContrasenaCorrectaBorraLaCuentaYTodosSusDatos() {
		when(encoder.matches("1234", "hash")).thenReturn(true);
		Lista lista = mock(Lista.class);
		when(lista.getId()).thenReturn(10L);
		when(listaRepository.findByUsuarioId(1L)).thenReturn(List.of(lista));

		service.eliminar("a@a.com", "1234");

		verify(listaObraRepository).deleteByListaId(10L);
		verify(listaRepository).deleteAll(List.of(lista));
		verify(favoritoRepository).deleteByUsuarioId(1L);
		verify(valoracionRepository).deleteByUsuarioId(1L);
		verify(resenaRepository).deleteByUsuarioId(1L);
		verify(actividadRepository).deleteByUsuarioId(1L);
		verify(estadoRepository).deleteByUsuarioId(1L);
		verify(notificacionRepository).deleteByUsuarioId(1L);
		verify(insigniaRepository).deleteByUsuarioId(1L);
		verify(preferenciasRepository).deleteByUsuarioId(1L);
		verify(obraRepository).desvincularAutor(1L);
		verify(puntosRepository).deleteByUsuarioId(1L);
		verify(logroRepository).deleteByUsuarioId(1L);
		verify(usuarioRepository).delete(usuario);
	}

	@Test
	void sinListasBorraLaCuentaIgualmente() {
		when(encoder.matches("1234", "hash")).thenReturn(true);
		when(listaRepository.findByUsuarioId(1L)).thenReturn(List.of());

		service.eliminar("a@a.com", "1234");

		verify(listaObraRepository, never()).deleteByListaId(any());
		verify(usuarioRepository).delete(usuario);
	}

	@Test
	void conUnaContrasenaIncorrectaNoBorraNada() {
		when(encoder.matches("mala", "hash")).thenReturn(false);

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> service.eliminar("a@a.com", "mala"));

		assertEquals("Contraseña incorrecta", e.getMessage());
		verify(usuarioRepository, never()).delete(any());
		verify(favoritoRepository, never()).deleteByUsuarioId(any());
	}

	@Test
	void conLaContrasenaNulaLanzaErrorYNoBorraNada() {
		assertThrows(IllegalArgumentException.class, () -> service.eliminar("a@a.com", null));

		verify(usuarioRepository, never()).delete(any());
	}
}
