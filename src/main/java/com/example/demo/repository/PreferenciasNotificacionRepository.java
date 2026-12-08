package com.example.demo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.PreferenciasNotificacion;

public interface PreferenciasNotificacionRepository extends JpaRepository<PreferenciasNotificacion, Long> {

	Optional<PreferenciasNotificacion> findByUsuarioId(Long usuarioId);

	void deleteByUsuarioId(Long usuarioId);
}