package com.sandoval.clubbeat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class DesempateCandidataId implements Serializable {

    @Column(name = "id_ronda", nullable = false)
    private Integer idRonda;

    @Column(name = "id_propuesta", nullable = false)
    private Integer idPropuesta;

    public DesempateCandidataId() {
    }

    public DesempateCandidataId(Integer idRonda, Integer idPropuesta) {
        this.idRonda = idRonda;
        this.idPropuesta = idPropuesta;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DesempateCandidataId that)) {
            return false;
        }
        return Objects.equals(idRonda, that.idRonda) && Objects.equals(idPropuesta, that.idPropuesta);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idRonda, idPropuesta);
    }
}
