package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.DesempateCandidata;
import com.sandoval.clubbeat.entity.DesempateCandidataId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DesempateCandidataRepository
        extends JpaRepository<DesempateCandidata, DesempateCandidataId> {

    List<DesempateCandidata> findById_IdRonda(Integer idRonda);

    long countById_IdRonda(Integer idRonda);

    boolean existsById_IdRondaAndId_IdPropuesta(Integer idRonda, Integer idPropuesta);
}
