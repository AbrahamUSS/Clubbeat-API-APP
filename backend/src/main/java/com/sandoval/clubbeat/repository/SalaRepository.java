package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Sala;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SalaRepository extends JpaRepository<Sala, Integer> {

    List<Sala> findByDiscoteca_IdDiscotecaOrderByNombreAsc(Integer idDiscoteca);

    List<Sala> findByDiscoteca_IdDiscotecaAndActivaTrueOrderByNombreAsc(Integer idDiscoteca);

    Optional<Sala> findByIdSalaAndDiscoteca_IdDiscoteca(Integer idSala, Integer idDiscoteca);

    boolean existsByDiscoteca_IdDiscotecaAndNombreIgnoreCase(Integer idDiscoteca, String nombre);
}
