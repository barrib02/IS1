package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.LogroUsuario;

public interface LogroUsuarioRepository extends JpaRepository<LogroUsuario, Long> {

	List<LogroUsuario> findByUsuarioId(Long usuarioId);

	void deleteByUsuarioId(Long usuarioId);
}