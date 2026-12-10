package com.sandoval.clubbeat.entity;

import com.sandoval.clubbeat.entity.enums.EstadoRonda;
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
@Table(name = "desempate_ronda")
public class DesempateRonda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ronda")
    private Integer idRonda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_sesion", nullable = false)
    private SesionMusical sesion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_membresia_dj", nullable = false)
    private Membresia membresiaDj;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 10)
    private EstadoRonda estado;

    @Column(name = "fecha_apertura", nullable = false)
    private Instant fechaApertura;

    @Column(name = "fecha_cierre")
    private Instant fechaCierre;

    @Column(name = "fecha_cierre_prevista")
    private Instant fechaCierrePrevista;

    public Integer getIdRonda() {
        return idRonda;
    }

    public void setIdRonda(Integer idRonda) {
        this.idRonda = idRonda;
    }

    public SesionMusical getSesion() {
        return sesion;
    }

    public void setSesion(SesionMusical sesion) {
        this.sesion = sesion;
    }

    public Membresia getMembresiaDj() {
        return membresiaDj;
    }

    public void setMembresiaDj(Membresia membresiaDj) {
        this.membresiaDj = membresiaDj;
    }

    public EstadoRonda getEstado() {
        return estado;
    }

    public void setEstado(EstadoRonda estado) {
        this.estado = estado;
    }

    public Instant getFechaApertura() {
        return fechaApertura;
    }

    public void setFechaApertura(Instant fechaApertura) {
        this.fechaApertura = fechaApertura;
    }

    public Instant getFechaCierre() {
        return fechaCierre;
    }

    public void setFechaCierre(Instant fechaCierre) {
        this.fechaCierre = fechaCierre;
    }

    public Instant getFechaCierrePrevista() {
        return fechaCierrePrevista;
    }

    public void setFechaCierrePrevista(Instant fechaCierrePrevista) {
        this.fechaCierrePrevista = fechaCierrePrevista;
    }
}
