package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SesionMusicalRepository extends JpaRepository<SesionMusical, Integer> {

    List<SesionMusical> findByEstadoOrderByInicioProgramadoAsc(EstadoSesion estado);

    List<SesionMusical> findByIdDiscotecaOrderByInicioProgramadoDesc(Integer idDiscoteca);

    List<SesionMusical> findByIdDiscotecaOrderByInicioProgramadoDescIdSesionDesc(Integer idDiscoteca);

    long countByIdSalaAndEstadoIn(Integer idSala, List<EstadoSesion> estados);

    List<SesionMusical> findByIdSalaAndEstadoIn(Integer idSala, List<EstadoSesion> estados);

    Optional<SesionMusical> findByIdSesionAndIdDiscoteca(Integer idSesion, Integer idDiscoteca);

    Optional<SesionMusical> findFirstByIdSalaAndEstadoInOrderByInicioProgramadoDesc(
            Integer idSala, List<EstadoSesion> estados);
}
