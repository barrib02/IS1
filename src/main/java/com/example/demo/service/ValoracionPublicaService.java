package com.example.demo.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.demo.dto.ValoracionPublicaResponse;
import com.example.demo.entity.Resena;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Valoracion;
import com.example.demo.repository.LikeValoracionRepository;
import com.example.demo.repository.ResenaRepository;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.repository.ValoracionRepository;

@Service
public class ValoracionPublicaService {

    private final ValoracionRepository valoraciones;
    private final ResenaRepository resenas;
    private final UsuarioRepository usuarios;
    private final LikeValoracionRepository likes;

    public ValoracionPublicaService(
            ValoracionRepository valoraciones,
            ResenaRepository resenas,
            UsuarioRepository usuarios,
            LikeValoracionRepository likes) {

        this.valoraciones = valoraciones;
        this.resenas = resenas;
        this.usuarios = usuarios;
        this.likes = likes;
    }

    public List<ValoracionPublicaResponse>
    obtenerPorObra(Long obraId) {

        return valoraciones.findByObraId(obraId)
                .stream()
                .map(this::convertir)
                .sorted(
                        Comparator.comparingLong(
                                ValoracionPublicaResponse::likes)
                                .reversed())
                .toList();
    }

    private ValoracionPublicaResponse convertir(
            Valoracion valoracion) {

        Resena resena =
                resenas
                .findByValoracionId(
                        valoracion.getId())
                .orElse(null);

        Usuario usuario =
                usuarios
                .findById(
                        valoracion.getUsuarioId())
                .orElse(null);

        long totalLikes =
                likes.countByValoracionId(
                        valoracion.getId());

        return new ValoracionPublicaResponse(
                valoracion.getId(),
                resena == null ? null : resena.getId(),
                valoracion.getUsuarioId(),
                usuario == null
                        ? "Usuario"
                        : usuario.getNombre(),
                valoracion.getPuntuacion(),
                resena == null
                        ? ""
                        : resena.getTexto(),
                totalLikes
        );
    }
}