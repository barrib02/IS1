package com.example.demo.repository;

import com.example.demo.entity.Resena;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResenaRepository extends JpaRepository<Resena, Long> {
    
    Optional<Resena> findByValoracionId(Long valoracionId);
    
    Optional<Resena> findByUsuarioIdAndObraId(Long usuarioId, Long obraId);
    
    List<Resena> findByUsuarioId(Long usuarioId);
    
    List<Resena> findByObraId(Long obraId);
    
    void deleteByUsuarioId(Long usuarioId);
    
    long countByObraId(Long obraId);

    // Nº de reseñas de cada obra, en una sola consulta: [obraId, total].
    @Query("SELECT r.obraId, COUNT(r) FROM Resena r GROUP BY r.obraId")
    List<Object[]> contarPorObra();
}