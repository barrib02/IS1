package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.PuntosUsuario;

public interface PuntosUsuarioRepository extends JpaRepository<PuntosUsuario, Long> {

	boolean existsByUsuarioIdAndClave(Long usuarioId, String clave);

	List<PuntosUsuario> findByUsuarioId(Long usuarioId);

	// Suma de todos los puntos del usuario (0 si no tiene ninguno).
	@Query("select coalesce(sum(p.puntos), 0L) from PuntosUsuario p where p.usuarioId = :usuarioId")
	long totalPuntos(@Param("usuarioId") Long usuarioId);

	void deleteByUsuarioId(Long usuarioId);
}
