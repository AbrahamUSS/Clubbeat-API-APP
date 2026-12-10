package com.sandoval.clubbeat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "desempate_voto")
public class DesempateVoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_voto_desempate")
    private Long idVotoDesempate;

    @Column(name = "id_ronda", nullable = false)
    private Integer idRonda;

    @Column(name = "id_propuesta", nullable = false)
    private Integer idPropuesta;

    @Column(name = "id_participacion", nullable = false)
    private Integer idParticipacion;

    @Column(name = "id_sesion", nullable = false)
    private Integer idSesion;

    @Column(name = "fecha_voto", nullable = false)
    private Instant fechaVoto;

    public Long getIdVotoDesempate() {
        return idVotoDesempate;
    }

    public void setIdVotoDesempate(Long idVotoDesempate) {
        this.idVotoDesempate = idVotoDesempate;
    }

    public Integer getIdRonda() {
        return idRonda;
    }

    public void setIdRonda(Integer idRonda) {
        this.idRonda = idRonda;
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

    public Integer getIdSesion() {
        return idSesion;
    }

    public void setIdSesion(Integer idSesion) {
        this.idSesion = idSesion;
    }

    public Instant getFechaVoto() {
        return fechaVoto;
    }

    public void setFechaVoto(Instant fechaVoto) {
        this.fechaVoto = fechaVoto;
    }
}
