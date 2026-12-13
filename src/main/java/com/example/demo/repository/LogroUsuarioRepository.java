package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.LogroUsuario;

public interface LogroUsuarioRepository extends JpaRepository<LogroUsuario, Long> {

	List<LogroUsuario> findByUsuarioId(Long usuarioId);

	// Concede el logro solo si no lo tenía (1 = concedido, 0 = ya lo tenía). Sin carreras entre peticiones.
	@Modifying
	@Query(value = "INSERT INTO logros_usuario (usuario_id, logro, fecha) VALUES (:usuarioId, :logro, now()) "
			+ "ON CONFLICT (usuario_id, logro) DO NOTHING", nativeQuery = true)
	int insertarSiNoExiste(@Param("usuarioId") Long usuarioId, @Param("logro") String logro);

	void deleteByUsuarioId(Long usuarioId);
}