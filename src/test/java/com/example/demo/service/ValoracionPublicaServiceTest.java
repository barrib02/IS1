package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.example.demo.dto.ValoracionPublicaResponse;
import com.example.demo.entity.Resena;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.LikeValoracionRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.repository.ValoracionRepository;

class ValoracionPublicaServiceTest {

    @Test
    void devuelveResenasDeLaObra() {

        ValoracionRepository valoraciones =
                mock(ValoracionRepository.class);

        ResenaRepository resenas =
                mock(ResenaRepository.class);

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        LikeValoracionRepository likes =
                mock(LikeValoracionRepository.class);

        ValoracionPublicaService servicio =
                new ValoracionPublicaService(
                        valoraciones,
                        resenas,
                        usuarios,
                        likes);

        Valoracion valoracion =
                new Valoracion(
                        1L,
                        20L,
                        5,
                        1L);

        when(valoraciones.findByObraId(20L))
                .thenReturn(List.of(valoracion));

        Resena resena = new Resena();

        resena.setId(1L);
        resena.setValoracionId(1L);
        resena.setTexto("Muy buena");

        when(resenas.findByValoracionId(1L))
                .thenReturn(Optional.of(resena));

        Usuario usuario = mock(Usuario.class);

        when(usuario.getNombre())
                .thenReturn("Pepe");

        when(usuarios.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(likes.countByValoracionId(1L))
                .thenReturn(4L);

        List<ValoracionPublicaResponse> resultado =
                servicio.obtenerPorObra(20L);

        assertEquals(
                1,
                resultado.size());

        assertEquals(
                "Pepe",
                resultado.get(0).autor());
    }

    @Test
    void ordenaPorLikesDescendentes() {

        ValoracionRepository valoraciones =
                mock(ValoracionRepository.class);

        ResenaRepository resenas =
                mock(ResenaRepository.class);

        UsuarioRepository usuarios =
                mock(UsuarioRepository.class);

        LikeValoracionRepository likes =
                mock(LikeValoracionRepository.class);

        ValoracionPublicaService servicio =
                new ValoracionPublicaService(
                        valoraciones,
                        resenas,
                        usuarios,
                        likes);

        Valoracion v1 =
                new Valoracion(
                        1L,
                        1L,
                        5,
                        1L);

        Valoracion v2 =
                new Valoracion(
                        2L,
                        1L,
                        5,
                        2L);

        when(valoraciones.findByObraId(1L))
                .thenReturn(
                        List.of(v1, v2));

        when(resenas.findByValoracionId(anyLong()))
                .thenReturn(Optional.empty());

        when(usuarios.findById(anyLong()))
                .thenReturn(Optional.empty());

        when(likes.countByValoracionId(1L))
                .thenReturn(20L);

        when(likes.countByValoracionId(2L))
                .thenReturn(5L);

        List<ValoracionPublicaResponse> resultado =
                servicio.obtenerPorObra(1L);

        assertEquals(
                1L,
                resultado.get(0).valoracionId());

        assertEquals(
                2L,
                resultado.get(1).valoracionId());
    }
}