package com.sandoval.clubbeat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "configuracion_propuesta")
public class ConfiguracionPropuesta {

    @Id
    @Column(name = "id_configuracion")
    private Short idConfiguracion;

    @Column(name = "max_propuestas_por_participante", nullable = false)
    private Integer maxPropuestasPorParticipante;

    @Column(name = "segundos_entre_propuestas", nullable = false)
    private Integer segundosEntrePropuestas;

    @Column(name = "duracion_desempate_segundos", nullable = false)
    private Integer duracionDesempateSegundos;

    public Short getIdConfiguracion() {
        return idConfiguracion;
    }

    public void setIdConfiguracion(Short idConfiguracion) {
        this.idConfiguracion = idConfiguracion;
    }

    public Integer getMaxPropuestasPorParticipante() {
        return maxPropuestasPorParticipante;
    }

    public void setMaxPropuestasPorParticipante(Integer maxPropuestasPorParticipante) {
        this.maxPropuestasPorParticipante = maxPropuestasPorParticipante;
    }

    public Integer getSegundosEntrePropuestas() {
        return segundosEntrePropuestas;
    }

    public void setSegundosEntrePropuestas(Integer segundosEntrePropuestas) {
        this.segundosEntrePropuestas = segundosEntrePropuestas;
    }

    public Integer getDuracionDesempateSegundos() {
        return duracionDesempateSegundos;
    }

    public void setDuracionDesempateSegundos(Integer duracionDesempateSegundos) {
        this.duracionDesempateSegundos = duracionDesempateSegundos;
    }
}
