package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.example.demo.entity.Usuario;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.repository.SancionUsuarioRepository;

class ModeracionUsuariosServiceTest {

    @Test
    void suspenderUsuarioMarcaLaCuentaComoSuspendida() {

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        SancionUsuarioRepository sanciones =
                mock(SancionUsuarioRepository.class);

        ModeracionUsuariosService service =
                new ModeracionUsuariosService(
                        usuarios,
                        sanciones);

        Usuario usuario =
                new Usuario();

        usuario.setSuspendido(false);

        when(
            usuarios.findById(1L))
            .thenReturn(
                Optional.of(usuario));

        service.suspender(
                1L,
                10L,
                "Spam");

        assertTrue(
                usuario.isSuspendido());

        verify(usuarios)
                .save(usuario);

        verify(sanciones)
                .save(any());
    }

    @Test
    void restaurarUsuarioVuelveAActivarla() {

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        SancionUsuarioRepository sanciones =
                mock(SancionUsuarioRepository.class);

        ModeracionUsuariosService service =
                new ModeracionUsuariosService(
                        usuarios,
                        sanciones);

        Usuario usuario =
                new Usuario();

        usuario.setSuspendido(true);

        when(
            usuarios.findById(1L))
            .thenReturn(
                Optional.of(usuario));

        service.restaurar(
                1L,
                10L,
                "Revisión");

        assertFalse(
                usuario.isSuspendido());

        verify(usuarios)
                .save(usuario);

        verify(sanciones)
                .save(any());
    }

    @Test
    void devuelveHistorialDeUsuario() {

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        SancionUsuarioRepository sanciones =
                mock(SancionUsuarioRepository.class);

        ModeracionUsuariosService service =
                new ModeracionUsuariosService(
                        usuarios,
                        sanciones);

        when(
            sanciones.findByUsuarioIdOrderByFechaDesc(
                    1L))
            .thenReturn(
                java.util.List.of());

        assertNotNull(
                service.historial(1L));
    }
    
    @Test
    void devuelveHistorialCompleto() {

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        SancionUsuarioRepository sanciones =
                mock(SancionUsuarioRepository.class);

        ModeracionUsuariosService service =
                new ModeracionUsuariosService(
                        usuarios,
                        sanciones);

        when(
            sanciones.findAllByOrderByFechaDesc())
            .thenReturn(
                java.util.List.of());

        assertNotNull(
                service.historialCompleto());
    }
}