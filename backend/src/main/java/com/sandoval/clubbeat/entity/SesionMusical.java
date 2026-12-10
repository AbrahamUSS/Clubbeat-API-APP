package com.sandoval.clubbeat.entity;

import com.sandoval.clubbeat.entity.enums.EstadoSesion;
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
@Table(name = "sesion_musical")
public class SesionMusical {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sesion")
    private Integer idSesion;

    @Column(name = "id_discoteca", nullable = false)
    private Integer idDiscoteca;

    @Column(name = "id_sala", nullable = false)
    private Integer idSala;

    @Column(name = "id_membresia_dj", nullable = false)
    private Integer idMembresiaDj;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoSesion estado;

    @Column(name = "inicio_programado", nullable = false)
    private Instant inicioProgramado;

    @Column(name = "fecha_inicio_real")
    private Instant fechaInicioReal;

    @Column(name = "fecha_fin_real")
    private Instant fechaFinReal;

    @Column(name = "hash_codigo_acceso")
    private byte[] hashCodigoAcceso;

    @Column(name = "expiracion_codigo_acceso")
    private Instant expiracionCodigoAcceso;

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

    public Integer getIdSala() {
        return idSala;
    }

    public void setIdSala(Integer idSala) {
        this.idSala = idSala;
    }

    public Integer getIdMembresiaDj() {
        return idMembresiaDj;
    }

    public void setIdMembresiaDj(Integer idMembresiaDj) {
        this.idMembresiaDj = idMembresiaDj;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public EstadoSesion getEstado() {
        return estado;
    }

    public void setEstado(EstadoSesion estado) {
        this.estado = estado;
    }

    public Instant getInicioProgramado() {
        return inicioProgramado;
    }

    public void setInicioProgramado(Instant inicioProgramado) {
        this.inicioProgramado = inicioProgramado;
    }

    public Instant getFechaInicioReal() {
        return fechaInicioReal;
    }

    public void setFechaInicioReal(Instant fechaInicioReal) {
        this.fechaInicioReal = fechaInicioReal;
    }

    public Instant getFechaFinReal() {
        return fechaFinReal;
    }

    public void setFechaFinReal(Instant fechaFinReal) {
        this.fechaFinReal = fechaFinReal;
    }

    public byte[] getHashCodigoAcceso() {
        return hashCodigoAcceso;
    }

    public void setHashCodigoAcceso(byte[] hashCodigoAcceso) {
        this.hashCodigoAcceso = hashCodigoAcceso;
    }

    public Instant getExpiracionCodigoAcceso() {
        return expiracionCodigoAcceso;
    }

    public void setExpiracionCodigoAcceso(Instant expiracionCodigoAcceso) {
        this.expiracionCodigoAcceso = expiracionCodigoAcceso;
    }
}
