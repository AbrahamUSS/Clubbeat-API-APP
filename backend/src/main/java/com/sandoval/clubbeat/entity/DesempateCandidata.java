package com.sandoval.clubbeat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "desempate_candidata")
public class DesempateCandidata {

    @EmbeddedId
    private DesempateCandidataId id;

    @Column(name = "id_sesion", nullable = false)
    private Integer idSesion;

    public DesempateCandidataId getId() {
        return id;
    }

    public void setId(DesempateCandidataId id) {
        this.id = id;
    }

    public Integer getIdSesion() {
        return idSesion;
    }

    public void setIdSesion(Integer idSesion) {
        this.idSesion = idSesion;
    }
}
