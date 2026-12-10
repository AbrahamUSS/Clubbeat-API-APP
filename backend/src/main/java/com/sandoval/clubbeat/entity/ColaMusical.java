package com.sandoval.clubbeat.entity;

import com.sandoval.clubbeat.entity.enums.EstadoCola;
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
@Table(name = "cola_musical")
public class ColaMusical {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cola")
    private Integer idCola;

    @Column(name = "id_sesion", nullable = false)
    private Integer idSesion;

    @Column(name = "id_propuesta", nullable = false)
    private Integer idPropuesta;

    @Column(name = "orden", nullable = false)
    private Integer orden;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoCola estado;

    @Column(name = "fecha_incorporacion", nullable = false)
    private Instant fechaIncorporacion;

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

    public Integer getIdPropuesta() {
        return idPropuesta;
    }

    public void setIdPropuesta(Integer idPropuesta) {
        this.idPropuesta = idPropuesta;
    }

    public Integer getOrden() {
        return orden;
    }

    public void setOrden(Integer orden) {
        this.orden = orden;
    }

    public EstadoCola getEstado() {
        return estado;
    }

    public void setEstado(EstadoCola estado) {
        this.estado = estado;
    }

    public Instant getFechaIncorporacion() {
        return fechaIncorporacion;
    }

    public void setFechaIncorporacion(Instant fechaIncorporacion) {
        this.fechaIncorporacion = fechaIncorporacion;
    }
}
