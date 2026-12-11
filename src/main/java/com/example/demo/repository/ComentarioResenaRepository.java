package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.example.demo.entity.ComentarioResena;

public interface ComentarioResenaRepository extends JpaRepository<ComentarioResena, Long> {

	// Comentarios de una reseña, del más antiguo al más reciente.
	List<ComentarioResena> findByResenaIdOrderByFechaAsc(Long resenaId);

	// Para limpiar al borrar una reseña o una cuenta.
	void deleteByResenaId(Long resenaId);

	void deleteByUsuarioId(Long usuarioId);
	
	long countByResenaId(Long resenaId);

	// Nº de comentarios que recibe cada obra (suma de los de sus reseñas): [obraId, total].
	@Query("SELECT r.obraId, COUNT(c) FROM ComentarioResena c, Resena r WHERE c.resenaId = r.id GROUP BY r.obraId")
	List<Object[]> contarPorObra();
	

	// Para la insignia "Conversador".
	long countByUsuarioId(Long usuarioId);
}
