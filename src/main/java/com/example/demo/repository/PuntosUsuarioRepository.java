package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.PuntosUsuario;

public interface PuntosUsuarioRepository extends JpaRepository<PuntosUsuario, Long> {

	boolean existsByUsuarioIdAndClave(Long usuarioId, String clave);

	List<PuntosUsuario> findByUsuarioId(Long usuarioId);

	// Suma de todos los puntos del usuario (0 si no tiene ninguno).
	@Query("select coalesce(sum(p.puntos), 0L) from PuntosUsuario p where p.usuarioId = :usuarioId")
	long totalPuntos(@Param("usuarioId") Long usuarioId);

	// Inserta los puntos solo si no existen ya (devuelve 1 si los ha insertado y 0 si ya estaban).
	// Lo resuelve la propia base de datos, así que dos peticiones a la vez no pueden duplicarlos.
	@Modifying
	@Query(value = "INSERT INTO puntos_usuario (usuario_id, clave, puntos, fecha) "
			+ "VALUES (:usuarioId, :clave, :puntos, now()) ON CONFLICT (usuario_id, clave) DO NOTHING", nativeQuery = true)
	int insertarSiNoExiste(@Param("usuarioId") Long usuarioId, @Param("clave") String clave,
			@Param("puntos") int puntos);

	void deleteByUsuarioId(Long usuarioId);
}
