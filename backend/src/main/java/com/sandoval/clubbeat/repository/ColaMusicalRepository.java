package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.ColaMusical;
import com.sandoval.clubbeat.entity.enums.EstadoCola;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ColaMusicalRepository extends JpaRepository<ColaMusical, Integer> {

    List<ColaMusical> findByIdSesionOrderByOrdenAsc(Integer idSesion);

    Optional<ColaMusical> findFirstByIdSesionAndEstadoOrderByOrdenAsc(
            Integer idSesion, EstadoCola estado);

    Optional<ColaMusical> findByIdPropuesta(Integer idPropuesta);

    Optional<ColaMusical> findFirstByIdSesionOrderByOrdenDesc(Integer idSesion);
}
