package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.example.demo.entity.LikeValoracion;
import com.example.demo.entity.Resena;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.LikeValoracionRepository;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.repository.ValoracionRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.NotificacionSeguimientoRepository;

class LikeValoracionServiceTest {

	@Test
	void creaLikeSiNoExiste() {

	    LikeValoracionRepository likes =
	            mock(LikeValoracionRepository.class);

	    UsuarioRepository usuarios =
	            mock(UsuarioRepository.class);

	    ValoracionRepository valoraciones =
	            mock(ValoracionRepository.class);

	    ResenaRepository resenas =
	            mock(ResenaRepository.class);

	    NotificacionSeguimientoRepository notificaciones =
	            mock(NotificacionSeguimientoRepository.class);

	    LikeValoracionService servicio =
	            new LikeValoracionService(
	                    likes,
	                    usuarios,
	                    valoraciones,
	                    resenas,
	                    notificaciones);
		org.springframework.test.util.ReflectionTestUtils.setField(servicio, "preferencias", preferenciasQueSiempreAvisan());

	    Usuario usuario =
	            mock(Usuario.class);

	    when(usuario.getId())
	            .thenReturn(1L);

	    when(usuario.getNombre())
	            .thenReturn("Pepe");

	    when(usuarios.findByEmail("a@a.com"))
	            .thenReturn(Optional.of(usuario));

	    when(likes.findByUsuarioIdAndValoracionId(
	            1L,
	            10L))
	            .thenReturn(Optional.empty());

	    Valoracion valoracion =
	            new Valoracion();

	    valoracion.setId(10L);
	    valoracion.setUsuarioId(2L);

	    when(valoraciones.findById(10L))
	            .thenReturn(Optional.of(valoracion));

	    Resena resena =
	            new Resena();

	    resena.setUsuarioId(2L);
	    resena.setObraId(50L);

	    when(resenas.findByValoracionId(10L))
	            .thenReturn(Optional.of(resena));

	    when(likes.countByValoracionId(10L))
	            .thenReturn(1L);

	    long resultado =
	            servicio.toggleLike(
	                    "a@a.com",
	                    10L);

	    assertEquals(
	            1L,
	            resultado);

	    verify(likes)
	            .save(any(LikeValoracion.class));
	}

	@Test
	void eliminaLikeSiYaExiste() {

	    LikeValoracionRepository likes =
	            mock(LikeValoracionRepository.class);

	    UsuarioRepository usuarios =
	            mock(UsuarioRepository.class);

	    ValoracionRepository valoraciones =
	            mock(ValoracionRepository.class);

	    ResenaRepository resenas =
	            mock(ResenaRepository.class);

	    NotificacionSeguimientoRepository notificaciones =
	            mock(NotificacionSeguimientoRepository.class);

	    LikeValoracionService servicio =
	            new LikeValoracionService(
	                    likes,
	                    usuarios,
	                    valoraciones,
	                    resenas,
	                    notificaciones);
		org.springframework.test.util.ReflectionTestUtils.setField(servicio, "preferencias", preferenciasQueSiempreAvisan());

	    Usuario usuario =
	            mock(Usuario.class);

	    when(usuario.getId())
	            .thenReturn(1L);

	    when(usuarios.findByEmail("a@a.com"))
	            .thenReturn(Optional.of(usuario));

	    LikeValoracion like =
	            new LikeValoracion(
	                    1L,
	                    10L);

	    when(likes.findByUsuarioIdAndValoracionId(
	            1L,
	            10L))
	            .thenReturn(Optional.of(like));

	    when(likes.countByValoracionId(10L))
	            .thenReturn(0L);

	    long resultado =
	            servicio.toggleLike(
	                    "a@a.com",
	                    10L);

	    assertEquals(
	            0L,
	            resultado);

	    verify(likes)
	            .delete(like);
	}

    @Test
    void cuentaLikes() {

        LikeValoracionRepository likes =
                mock(LikeValoracionRepository.class);

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        ValoracionRepository valoraciones =
                mock(ValoracionRepository.class);

        ResenaRepository resenas =
                mock(ResenaRepository.class);

        NotificacionSeguimientoRepository notificaciones =
                mock(NotificacionSeguimientoRepository.class);

        LikeValoracionService servicio =
                new LikeValoracionService(
                        likes,
                        usuarios,
                        valoraciones,
                        resenas,
                        notificaciones);
		org.springframework.test.util.ReflectionTestUtils.setField(servicio, "preferencias", preferenciasQueSiempreAvisan());

        when(likes.countByValoracionId(10L))
                .thenReturn(7L);

        assertEquals(
                7L,
                servicio.contarLikes(10L));
    }
    @Test
    void crearLikeGeneraNotificacion() {

        LikeValoracionRepository likes =
                mock(LikeValoracionRepository.class);

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        ValoracionRepository valoraciones =
                mock(ValoracionRepository.class);

        ResenaRepository resenas =
                mock(ResenaRepository.class);

        NotificacionSeguimientoRepository notificaciones =
                mock(NotificacionSeguimientoRepository.class);

        LikeValoracionService servicio =
                new LikeValoracionService(
                        likes,
                        usuarios,
                        valoraciones,
                        resenas,
                        notificaciones);
		org.springframework.test.util.ReflectionTestUtils.setField(servicio, "preferencias", preferenciasQueSiempreAvisan());

        Usuario usuario =
                mock(Usuario.class);

        when(usuario.getId())
                .thenReturn(1L);

        when(usuario.getNombre())
                .thenReturn("Pepe");

        when(
            usuarios.findByEmail(
                "pepe@shelfie.com"))
            .thenReturn(
                Optional.of(usuario));

        when(
            likes.findByUsuarioIdAndValoracionId(
                1L,
                10L))
            .thenReturn(
                Optional.empty());

        Valoracion valoracion =
                new Valoracion();

        valoracion.setId(10L);

        when(
            valoraciones.findById(10L))
            .thenReturn(
                Optional.of(valoracion));

        Resena resena =
                new Resena();

        resena.setUsuarioId(2L);
        resena.setObraId(50L);

        when(
            resenas.findByValoracionId(10L))
            .thenReturn(
                Optional.of(resena));

        servicio.toggleLike(
                "pepe@shelfie.com",
                10L);

        verify(notificaciones)
                .save(any());
    }

	// El servicio recibe las preferencias por @Autowired en un campo; en estas pruebas
	// sin Spring lo asignamos a mano con unas preferencias que siempre permiten el aviso.
	private static com.example.demo.service.PreferenciasNotificacionService preferenciasQueSiempreAvisan() {
		com.example.demo.service.PreferenciasNotificacionService p = org.mockito.Mockito
				.mock(com.example.demo.service.PreferenciasNotificacionService.class);
		org.mockito.Mockito.when(p.permite(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyString()))
				.thenReturn(true);
		return p;
	}
}
