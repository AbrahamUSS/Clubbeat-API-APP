package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.DjSala;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DjSalaRepository extends JpaRepository<DjSala, Integer> {

    Optional<DjSala> findBySala_IdSalaAndActivaTrue(Integer idSala);

    Optional<DjSala> findBySala_IdSalaAndMembresiaDj_IdMembresia(Integer idSala, Integer idMembresia);

    List<DjSala> findByMembresiaDj_IdMembresiaAndActivaTrue(Integer idMembresia);

    List<DjSala> findBySala_IdSala(Integer idSala);

    boolean existsBySala_IdSalaAndMembresiaDj_IdMembresiaAndActivaTrue(
            Integer idSala, Integer idMembresia);
}
