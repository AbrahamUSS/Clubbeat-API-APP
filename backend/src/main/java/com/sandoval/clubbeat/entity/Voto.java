package com.sandoval.clubbeat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "voto")
public class Voto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_voto")
    private Long idVoto;

    @Column(name = "id_sesion", nullable = false)
    private Integer idSesion;

    @Column(name = "id_propuesta", nullable = false)
    private Integer idPropuesta;

    @Column(name = "id_participacion", nullable = false)
    private Integer idParticipacion;

    @Column(name = "fecha_voto", nullable = false)
    private Instant fechaVoto;

    public Long getIdVoto() {
        return idVoto;
    }

    public void setIdVoto(Long idVoto) {
        this.idVoto = idVoto;
    }

    public Integer getIdSesion() {
        return idSesion;
    }

    public void setIdSesion(Integer idSesion) {
        this.idSesion = idSesion;
    }

    public Integer getIdPropuesta() {
        return idPropuesta;
    }

    public void setIdPropuesta(Integer idPropuesta) {
        this.idPropuesta = idPropuesta;
    }

    public Integer getIdParticipacion() {
        return idParticipacion;
    }

    public void setIdParticipacion(Integer idParticipacion) {
        this.idParticipacion = idParticipacion;
    }

    public Instant getFechaVoto() {
        return fechaVoto;
    }

    public void setFechaVoto(Instant fechaVoto) {
        this.fechaVoto = fechaVoto;
    }
}
