package com.example.demo.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    public List<ValoracionPublicaResponse> obtenerPorObra(Long obraId) {

        List<ValoracionPublicaResponse> resultado = new ArrayList<>();
        Set<Long> resenasIncluidas = new HashSet<>();

        // 1) Valoraciones (con su reseña si la tienen): igual que antes.
        for (Valoracion v : valoraciones.findByObraId(obraId)) {
            ValoracionPublicaResponse dto = convertir(v);
            if (dto.resenaId() != null) {
                resenasIncluidas.add(dto.resenaId());
            }
            resultado.add(dto);
        }

        // 2) Reseñas que no han salido arriba: sin valoración enlazada
        //    (o con la valoración borrada). Antes no se veían.
        for (Resena r : resenas.findByObraId(obraId)) {
            if (resenasIncluidas.contains(r.getId())) {
                continue;
            }

            Usuario autor = usuarios.findById(r.getUsuarioId()).orElse(null);

            // Si el usuario puntuó la obra por separado, mostramos sus estrellas.
            Integer puntuacion = valoraciones
                    .findByUsuarioIdAndObraId(r.getUsuarioId(), obraId)
                    .map(Valoracion::getPuntuacion)
                    .orElse(null);

            resultado.add(new ValoracionPublicaResponse(
                    null,                                   // sin valoración enlazada
                    r.getId(),
                    r.getUsuarioId(),
                    autor == null ? "Usuario" : autor.getNombre(),
                    puntuacion,
                    r.getTexto(),
                    0));                                    // los likes cuelgan de la valoración
        }

        resultado.sort(Comparator.comparingLong(ValoracionPublicaResponse::likes).reversed());
        return resultado;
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