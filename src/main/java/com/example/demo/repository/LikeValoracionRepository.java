package com.example.demo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.LikeValoracion;

public interface LikeValoracionRepository
        extends JpaRepository<LikeValoracion, Long> {

    Optional<LikeValoracion>
    findByUsuarioIdAndValoracionId(
            Long usuarioId,
            Long valoracionId);

    long countByValoracionId(
            Long valoracionId
    );

    // Total de "me gusta" que han recibido las valoraciones de un usuario.
    @Query("select count(l) from LikeValoracion l where l.valoracionId in "
            + "(select v.id from Valoracion v where v.usuarioId = :usuarioId)")
    long contarRecibidosPorUsuario(@Param("usuarioId") Long usuarioId);
}
