package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.InsigniaUsuario;

public interface InsigniaUsuarioRepository extends JpaRepository<InsigniaUsuario, Long> {

	List<InsigniaUsuario> findByUsuarioId(Long usuarioId);

	void deleteByUsuarioId(Long usuarioId);
}