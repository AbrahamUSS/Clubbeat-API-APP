package com.sandoval.clubbeat.entity;

import com.sandoval.clubbeat.entity.enums.AccionDecision;
import com.sandoval.clubbeat.entity.enums.EstadoPropuesta;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "historial_decisiones_dj")
public class HistorialDecisionDj {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_decision")
    private Long idDecision;

    @Column(name = "id_propuesta", nullable = false)
    private Integer idPropuesta;

    @Column(name = "id_sesion", nullable = false)
    private Integer idSesion;

    @Column(name = "id_discoteca", nullable = false)
    private Integer idDiscoteca;

    @Column(name = "id_membresia_dj", nullable = false)
    private Integer idMembresiaDj;

    @Enumerated(EnumType.STRING)
    @Column(name = "accion", nullable = false, length = 20)
    private AccionDecision accion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior", nullable = false, length = 25)
    private EstadoPropuesta estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", nullable = false, length = 25)
    private EstadoPropuesta estadoNuevo;

    @Column(name = "motivo", length = 500)
    private String motivo;

    @Column(name = "fecha_decision", nullable = false)
    private Instant fechaDecision;

    public Long getIdDecision() {
        return idDecision;
    }

    public void setIdDecision(Long idDecision) {
        this.idDecision = idDecision;
    }

    public Integer getIdPropuesta() {
        return idPropuesta;
    }

    public void setIdPropuesta(Integer idPropuesta) {
        this.idPropuesta = idPropuesta;
    }

    public Integer getIdSesion() {
        return idSesion;
    }

    public void setIdSesion(Integer idSesion) {
        this.idSesion = idSesion;
    }

    public Integer getIdDiscoteca() {
        return idDiscoteca;
    }

    public void setIdDiscoteca(Integer idDiscoteca) {
        this.idDiscoteca = idDiscoteca;
    }

    public Integer getIdMembresiaDj() {
        return idMembresiaDj;
    }

    public void setIdMembresiaDj(Integer idMembresiaDj) {
        this.idMembresiaDj = idMembresiaDj;
    }

    public AccionDecision getAccion() {
        return accion;
    }

    public void setAccion(AccionDecision accion) {
        this.accion = accion;
    }

    public EstadoPropuesta getEstadoAnterior() {
        return estadoAnterior;
    }

    public void setEstadoAnterior(EstadoPropuesta estadoAnterior) {
        this.estadoAnterior = estadoAnterior;
    }

    public EstadoPropuesta getEstadoNuevo() {
        return estadoNuevo;
    }

    public void setEstadoNuevo(EstadoPropuesta estadoNuevo) {
        this.estadoNuevo = estadoNuevo;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public Instant getFechaDecision() {
        return fechaDecision;
    }

    public void setFechaDecision(Instant fechaDecision) {
        this.fechaDecision = fechaDecision;
    }
}
