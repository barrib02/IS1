package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.demo.entity.Usuario;
import com.example.demo.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class PaisServiceTest {

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private PerfilService perfilService;

	@InjectMocks
	private PaisService paisService;

	@Test
	void debeTenerEspanaComoPaisPredeterminado() {

		Usuario usuario = new Usuario();

		assertEquals("ES", usuario.getPais());
	}

	@Test
	void debeRecuperarPaisGuardado() {

		Usuario usuario = new Usuario();
		usuario.setPais("MX");

		when(perfilService.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario);

		assertEquals("MX", paisService.obtenerPais("a@a.com"));
	}

	@Test
	void debeActualizarPais() {

		Usuario usuario = new Usuario();

		when(perfilService.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario);

		assertEquals("FR", paisService.actualizarPais("a@a.com", "FR"));

		assertEquals("FR", usuario.getPais());

		verify(usuarioRepository).save(usuario);
	}

	@Test
	void debeNormalizarCodigoPais() {

		Usuario usuario = new Usuario();

		when(perfilService.obtenerUsuarioPorEmail("a@a.com")).thenReturn(usuario);

		assertEquals("GB", paisService.actualizarPais("a@a.com", " gb "));

		assertEquals("GB", usuario.getPais());
	}

	@Test
	void debeRechazarPaisInexistente() {

		assertThrows(IllegalArgumentException.class, () -> paisService.actualizarPais("a@a.com", "ZZ"));

		verifyNoInteractions(usuarioRepository, perfilService);
	}

	@Test
	void debeRechazarPaisNulo() {

		assertThrows(IllegalArgumentException.class, () -> paisService.actualizarPais("a@a.com", null));

		verifyNoInteractions(usuarioRepository, perfilService);
	}

	@Test
	void debeRechazarPaisVacio() {

		assertThrows(IllegalArgumentException.class, () -> paisService.actualizarPais("a@a.com", " "));

		verifyNoInteractions(usuarioRepository, perfilService);
	}

	@Test
	void debeIncluirEspanaEnPaisesDisponibles() {

		assertTrue(paisService.obtenerPaises().stream()
				.anyMatch(p -> "ES".equals(p.get("codigo")) && "España".equals(p.get("nombre"))));
	}

	@Test
	void debeDevolverPaisesSinDuplicados() {

		var paises = paisService.obtenerPaises();

		assertEquals(paises.size(), paises.stream().map(p -> p.get("codigo")).distinct().count());
	}

	@Test
	void debeUsarEspanaSiElPaisAnteriorEsNulo() {

		Usuario usuario = new Usuario();
		usuario.setPais(null);

		assertEquals("ES", usuario.getPais());
	}
}