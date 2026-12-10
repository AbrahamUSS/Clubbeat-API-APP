package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Discoteca;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiscotecaRepository extends JpaRepository<Discoteca, Integer> {

    List<Discoteca> findByActivaTrueOrderByNombreAsc();
}
