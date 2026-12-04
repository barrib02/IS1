package com.example.demo.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Table;
import jakarta.persistence.Id;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "reportes",
       // Un usuario no puede reportar dos veces lo mismo.
       uniqueConstraints = @UniqueConstraint(
           columnNames = { "reportante_id", "tipo_contenido", "contenido_id" }))
public class Reporte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Quién reporta (id de usuario, como en el resto del proyecto).
    @Column(name = "reportante_id", nullable = false)
    private Long reportanteId;

    // Qué se reporta: reseña o comentario, y su id.
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_contenido", nullable = false, length = 20)
    private TipoContenido tipoContenido;

    @Column(name = "contenido_id", nullable = false)
    private Long contenidoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MotivoReporte motivo;

    // Explicación opcional del usuario.
    @Column(length = 500)
    private String detalle;

    // Todo reporte nace PENDIENTE.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReporte estado = EstadoReporte.PENDIENTE;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    // Datos de la revisión (null mientras esté pendiente).
    @Column(name = "revisado_por_id")
    private Long revisadoPorId;

    @Column(name = "fecha_revision")
    private LocalDateTime fechaRevision;

    @Column(name = "nota_moderador", length = 500)
    private String notaModerador;

    public Reporte() { }   // necesario para JPA

    public Reporte(Long reportanteId, TipoContenido tipoContenido, Long contenidoId,
                   MotivoReporte motivo, String detalle) {
        this.reportanteId = reportanteId;
        this.tipoContenido = tipoContenido;
        this.contenidoId = contenidoId;
        this.motivo = motivo;
        this.detalle = detalle;
    }

    // Getters de todos los campos y setters de estado, revisadoPorId,
    // fechaRevision y notaModerador (omitidos por brevedad: genéralos con el IDE).
    
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getReportanteId() {
        return reportanteId;
    }

    public void setReportanteId(Long reportanteId) {
        this.reportanteId = reportanteId;
    }

    public TipoContenido getTipoContenido() {
        return tipoContenido;
    }

    public void setTipoContenido(TipoContenido tipoContenido) {
        this.tipoContenido = tipoContenido;
    }

    public Long getContenidoId() {
        return contenidoId;
    }

    public void setContenidoId(Long contenidoId) {
        this.contenidoId = contenidoId;
    }

    public MotivoReporte getMotivo() {
        return motivo;
    }

    public void setMotivo(MotivoReporte motivo) {
        this.motivo = motivo;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public EstadoReporte getEstado() {
        return estado;
    }

    public void setEstado(EstadoReporte estado) {
        this.estado = estado;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public Long getRevisadoPorId() {
        return revisadoPorId;
    }

    public void setRevisadoPorId(Long revisadoPorId) {
        this.revisadoPorId = revisadoPorId;
    }

    public LocalDateTime getFechaRevision() {
        return fechaRevision;
    }

    public void setFechaRevision(LocalDateTime fechaRevision) {
        this.fechaRevision = fechaRevision;
    }

    public String getNotaModerador() {
        return notaModerador;
    }

    public void setNotaModerador(String notaModerador) {
        this.notaModerador = notaModerador;
    }
}