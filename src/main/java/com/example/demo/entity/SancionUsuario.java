package com.example.demo.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "sanciones_usuario")
public class SancionUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long usuarioId;

    private Long moderadorId;

    @Column(length = 1000)
    private String motivo;

    private boolean suspension;

    private LocalDateTime fecha;

    public SancionUsuario() {
    }

    public SancionUsuario(
            Long usuarioId,
            Long moderadorId,
            String motivo,
            boolean suspension) {

        this.usuarioId = usuarioId;
        this.moderadorId = moderadorId;
        this.motivo = motivo;
        this.suspension = suspension;
        this.fecha = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public Long getModeradorId() {
        return moderadorId;
    }

    public String getMotivo() {
        return motivo;
    }

    public boolean isSuspension() {
        return suspension;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}