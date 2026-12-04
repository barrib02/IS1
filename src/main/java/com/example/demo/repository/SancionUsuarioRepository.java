package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.SancionUsuario;

public interface SancionUsuarioRepository
        extends JpaRepository<SancionUsuario, Long> {

    List<SancionUsuario>
    findByUsuarioIdOrderByFechaDesc(
            Long usuarioId);
    
    List<SancionUsuario>
    findAllByOrderByFechaDesc();
}