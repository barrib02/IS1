package com.example.demo.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "likes_valoracion",
    uniqueConstraints = {
        @UniqueConstraint(
            columnNames = {
                "usuario_id",
                "valoracion_id"
            }
        )
    }
)
public class LikeValoracion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "valoracion_id", nullable = false)
    private Long valoracionId;

    public LikeValoracion() {
    }

    public LikeValoracion(
            Long usuarioId,
            Long valoracionId) {

        this.usuarioId = usuarioId;
        this.valoracionId = valoracionId;
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public Long getValoracionId() {
        return valoracionId;
    }
}