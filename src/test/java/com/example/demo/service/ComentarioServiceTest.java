package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.ComentarioResponse;
import com.example.demo.entity.ComentarioResena;
import com.example.demo.entity.Resena;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.ComentarioResenaRepository;
import com.example.demo.repository.NotificacionSeguimientoRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.UsuarioRepository;

class ComentarioServiceTest {

    @Test
    void noPermiteComentarioVacio() {

        ComentarioResenaRepository comentarios =
                mock(ComentarioResenaRepository.class);

        ResenaRepository resenas =
                mock(ResenaRepository.class);

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        NotificacionSeguimientoRepository notificaciones =
                mock(NotificacionSeguimientoRepository.class);

        ComentarioService servicio =
                new ComentarioService(
                        comentarios,
                        resenas,
                        usuarios,
                        notificaciones);
		org.springframework.test.util.ReflectionTestUtils.setField(servicio, "preferencias", preferenciasQueSiempreAvisan());

        Usuario usuario = mock(Usuario.class);

        when(usuarios.findByEmail("a@a.com"))
                .thenReturn(Optional.of(usuario));

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.crear(
                        "a@a.com",
                        1L,
                        "   "));
    }

    @Test
    void creaComentarioValido() {

        ComentarioResenaRepository comentarios =
                mock(ComentarioResenaRepository.class);

        ResenaRepository resenas =
                mock(ResenaRepository.class);

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        NotificacionSeguimientoRepository notificaciones =
                mock(NotificacionSeguimientoRepository.class);

        ComentarioService servicio =
                new ComentarioService(
                        comentarios,
                        resenas,
                        usuarios,
                        notificaciones);
		org.springframework.test.util.ReflectionTestUtils.setField(servicio, "preferencias", preferenciasQueSiempreAvisan());

        Usuario usuario = mock(Usuario.class);

        when(usuario.getId()).thenReturn(1L);
        when(usuario.getNombre()).thenReturn("Pepe");

        Resena resena = mock(Resena.class);

        when(resena.getUsuarioId()).thenReturn(2L);
        when(resena.getObraId()).thenReturn(10L);

        when(usuarios.findByEmail("pepe@shelfie.com"))
                .thenReturn(Optional.of(usuario));

        when(resenas.findById(1L))
                .thenReturn(Optional.of(resena));

        ComentarioResponse respuesta =
                servicio.crear(
                        "pepe@shelfie.com",
                        1L,
                        "Muy buena reseña");

        assertEquals(
                "Muy buena reseña",
                respuesta.texto());

        verify(comentarios)
                .save(any(ComentarioResena.class));
    }

    @Test
    void editarComentarioAjenoLanzaForbidden() {

        ComentarioResenaRepository comentarios =
                mock(ComentarioResenaRepository.class);

        ResenaRepository resenas =
                mock(ResenaRepository.class);

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        NotificacionSeguimientoRepository notificaciones =
                mock(NotificacionSeguimientoRepository.class);

        ComentarioService servicio =
                new ComentarioService(
                        comentarios,
                        resenas,
                        usuarios,
                        notificaciones);
		org.springframework.test.util.ReflectionTestUtils.setField(servicio, "preferencias", preferenciasQueSiempreAvisan());

        Usuario usuario = mock(Usuario.class);

        when(usuario.getId()).thenReturn(1L);

        when(usuarios.findByEmail("yo@shelfie.com"))
                .thenReturn(Optional.of(usuario));

        ComentarioResena comentario =
                new ComentarioResena(
                        1L,
                        2L,
                        "texto");

        when(comentarios.findById(1L))
                .thenReturn(Optional.of(comentario));

        assertThrows(
                ResponseStatusException.class,
                () -> servicio.editar(
                        "yo@shelfie.com",
                        1L,
                        "nuevo texto"));
    }

    @Test
    void eliminarComentarioPropio() {

        ComentarioResenaRepository comentarios =
                mock(ComentarioResenaRepository.class);

        ResenaRepository resenas =
                mock(ResenaRepository.class);

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        NotificacionSeguimientoRepository notificaciones =
                mock(NotificacionSeguimientoRepository.class);

        ComentarioService servicio =
                new ComentarioService(
                        comentarios,
                        resenas,
                        usuarios,
                        notificaciones);
		org.springframework.test.util.ReflectionTestUtils.setField(servicio, "preferencias", preferenciasQueSiempreAvisan());

        Usuario usuario = mock(Usuario.class);

        when(usuario.getId()).thenReturn(1L);

        when(usuarios.findByEmail("yo@shelfie.com"))
                .thenReturn(Optional.of(usuario));

        ComentarioResena comentario =
                new ComentarioResena(
                        1L,
                        1L,
                        "texto");

        when(comentarios.findById(1L))
                .thenReturn(Optional.of(comentario));

        servicio.eliminar(
                "yo@shelfie.com",
                1L);

        verify(comentarios)
                .delete(comentario);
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
