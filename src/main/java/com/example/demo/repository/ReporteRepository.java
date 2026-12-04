package com.example.demo.repository;


import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.EstadoReporte;
import com.example.demo.entity.Reporte;
import com.example.demo.entity.TipoContenido;

public interface ReporteRepository extends JpaRepository<Reporte, Long> {

    // Panel de moderación: reportes por estado, los más antiguos primero.
    List<Reporte> findByEstadoOrderByFechaAsc(EstadoReporte estado);

    // Para impedir reportes duplicados del mismo usuario.
    boolean existsByReportanteIdAndTipoContenidoAndContenidoId(
            Long reportanteId, TipoContenido tipo, Long contenidoId);

    // Todos los reportes pendientes sobre un mismo contenido
    // (al eliminarlo, se cierran todos de golpe).
    List<Reporte> findByTipoContenidoAndContenidoIdAndEstado(
            TipoContenido tipo, Long contenidoId, EstadoReporte estado);
}