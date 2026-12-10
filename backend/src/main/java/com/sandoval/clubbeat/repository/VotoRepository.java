package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Voto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VotoRepository extends JpaRepository<Voto, Long> {

    long countByIdPropuesta(Integer idPropuesta);

    Optional<Voto> findByIdPropuestaAndIdParticipacion(Integer idPropuesta, Integer idParticipacion);

    boolean existsByIdPropuestaAndIdParticipacion(Integer idPropuesta, Integer idParticipacion);

    List<Voto> findByIdSesion(Integer idSesion);
}
