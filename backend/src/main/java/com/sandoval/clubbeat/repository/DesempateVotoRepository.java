package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.DesempateVoto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DesempateVotoRepository extends JpaRepository<DesempateVoto, Long> {

    long countByIdRondaAndIdPropuesta(Integer idRonda, Integer idPropuesta);

    long countByIdRonda(Integer idRonda);

    Optional<DesempateVoto> findByIdRondaAndIdParticipacion(Integer idRonda, Integer idParticipacion);

    boolean existsByIdRondaAndIdParticipacion(Integer idRonda, Integer idParticipacion);

    List<DesempateVoto> findByIdRonda(Integer idRonda);
}
