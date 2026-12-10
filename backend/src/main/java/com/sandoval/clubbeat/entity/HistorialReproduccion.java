package com.sandoval.clubbeat.entity;

import com.sandoval.clubbeat.entity.enums.ResultadoReproduccion;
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
@Table(name = "historial_reproduccion")
public class HistorialReproduccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reproduccion")
    private Long idReproduccion;

    @Column(name = "id_cola", nullable = false)
    private Integer idCola;

    @Column(name = "id_sesion", nullable = false)
    private Integer idSesion;

    @Column(name = "id_discoteca", nullable = false)
    private Integer idDiscoteca;

    @Column(name = "id_membresia_dj", nullable = false)
    private Integer idMembresiaDj;

    @Column(name = "fecha_inicio", nullable = false)
    private Instant fechaInicio;

    @Column(name = "fecha_fin")
    private Instant fechaFin;

    @Enumerated(EnumType.STRING)
    @Column(name = "resultado", nullable = false, length = 20)
    private ResultadoReproduccion resultado;

    public Long getIdReproduccion() {
        return idReproduccion;
    }

    public void setIdReproduccion(Long idReproduccion) {
        this.idReproduccion = idReproduccion;
    }

    public Integer getIdCola() {
        return idCola;
    }

    public void setIdCola(Integer idCola) {
        this.idCola = idCola;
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

    public Instant getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(Instant fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public Instant getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(Instant fechaFin) {
        this.fechaFin = fechaFin;
    }

    public ResultadoReproduccion getResultado() {
        return resultado;
    }

    public void setResultado(ResultadoReproduccion resultado) {
        this.resultado = resultado;
    }
}
