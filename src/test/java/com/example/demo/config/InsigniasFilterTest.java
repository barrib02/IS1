package com.example.demo.config;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.example.demo.entity.Usuario;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.service.InsigniaService;

@ExtendWith(MockitoExtension.class)
class InsigniasFilterTest {

	@Mock
	private InsigniaService insigniaService;
	@Mock
	private UsuarioRepository usuarioRepository;

	private InsigniasFilter filtro;

	@BeforeEach
	void preparar() {
		filtro = new InsigniasFilter(insigniaService, usuarioRepository);
		SecurityContextHolder.getContext()
				.setAuthentication(UsernamePasswordAuthenticationToken.authenticated("a@a.com", null, List.of()));
	}

	@AfterEach
	void limpiar() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void evaluaLasInsigniasTrasUnaAccionQueModificaDatos() throws Exception {
		Usuario usuario = mock(Usuario.class);
		when(usuario.getId()).thenReturn(1L);
		when(usuarioRepository.findByEmail("a@a.com")).thenReturn(Optional.of(usuario));

		filtro.doFilter(new MockHttpServletRequest("POST", "/api/valoraciones"), new MockHttpServletResponse(),
				new MockFilterChain());

		verify(insigniaService).evaluar(1L);
	}

	@Test
	void noEvaluaEnPeticionesDeSoloLectura() throws Exception {
		filtro.doFilter(new MockHttpServletRequest("GET", "/api/valoraciones/ranking"),
				new MockHttpServletResponse(), new MockFilterChain());

		verifyNoInteractions(insigniaService);
	}

	@Test
	void noEvaluaSiLaPeticionHaFallado() throws Exception {
		MockHttpServletResponse respuesta = new MockHttpServletResponse();
		respuesta.setStatus(400);

		filtro.doFilter(new MockHttpServletRequest("POST", "/api/valoraciones"), respuesta,
				new MockFilterChain());

		verifyNoInteractions(insigniaService);
	}

	@Test
	void noEvaluaEnLasRutasDeAutenticacion() throws Exception {
		filtro.doFilter(new MockHttpServletRequest("POST", "/api/auth/login"), new MockHttpServletResponse(),
				new MockFilterChain());

		verifyNoInteractions(insigniaService);
	}
}