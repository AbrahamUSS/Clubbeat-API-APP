package com.sandoval.clubbeat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "dj_sala")
public class DjSala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_dj_sala")
    private Integer idDjSala;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_sala", nullable = false)
    private Sala sala;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_membresia_dj", nullable = false)
    private Membresia membresiaDj;

    @Column(name = "activa", nullable = false)
    private boolean activa;

    @Column(name = "fecha_asignacion", nullable = false)
    private Instant fechaAsignacion;

    public Integer getIdDjSala() {
        return idDjSala;
    }

    public void setIdDjSala(Integer idDjSala) {
        this.idDjSala = idDjSala;
    }

    public Sala getSala() {
        return sala;
    }

    public void setSala(Sala sala) {
        this.sala = sala;
    }

    public Membresia getMembresiaDj() {
        return membresiaDj;
    }

    public void setMembresiaDj(Membresia membresiaDj) {
        this.membresiaDj = membresiaDj;
    }

    public boolean isActiva() {
        return activa;
    }

    public void setActiva(boolean activa) {
        this.activa = activa;
    }

    public Instant getFechaAsignacion() {
        return fechaAsignacion;
    }

    public void setFechaAsignacion(Instant fechaAsignacion) {
        this.fechaAsignacion = fechaAsignacion;
    }
}
