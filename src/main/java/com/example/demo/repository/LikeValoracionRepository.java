package com.example.demo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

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
}