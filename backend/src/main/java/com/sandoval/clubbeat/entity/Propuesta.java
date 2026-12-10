package com.sandoval.clubbeat.entity;

import com.sandoval.clubbeat.entity.enums.EstadoPropuesta;
import com.sandoval.clubbeat.entity.enums.EstadoVotacion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "propuesta")
public class Propuesta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_propuesta")
    private Integer idPropuesta;

    @Column(name = "id_sesion", nullable = false)
    private Integer idSesion;

    @Column(name = "id_participacion", nullable = false)
    private Integer idParticipacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cancion", nullable = false)
    private Cancion cancion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 25)
    private EstadoPropuesta estado;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_votacion", nullable = false, length = 10)
    private EstadoVotacion estadoVotacion;

    @Column(name = "fecha_propuesta", nullable = false)
    private Instant fechaPropuesta;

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

    public Integer getIdParticipacion() {
        return idParticipacion;
    }

    public void setIdParticipacion(Integer idParticipacion) {
        this.idParticipacion = idParticipacion;
    }

    public Cancion getCancion() {
        return cancion;
    }

    public void setCancion(Cancion cancion) {
        this.cancion = cancion;
    }

    public EstadoPropuesta getEstado() {
        return estado;
    }

    public void setEstado(EstadoPropuesta estado) {
        this.estado = estado;
    }

    public EstadoVotacion getEstadoVotacion() {
        return estadoVotacion;
    }

    public void setEstadoVotacion(EstadoVotacion estadoVotacion) {
        this.estadoVotacion = estadoVotacion;
    }

    public Instant getFechaPropuesta() {
        return fechaPropuesta;
    }

    public void setFechaPropuesta(Instant fechaPropuesta) {
        this.fechaPropuesta = fechaPropuesta;
    }
}
