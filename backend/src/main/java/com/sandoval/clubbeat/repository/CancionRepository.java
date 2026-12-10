package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Cancion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CancionRepository extends JpaRepository<Cancion, Integer> {

    List<Cancion> findByActivaTrueOrderByTituloAsc();

    List<Cancion> findByActivaTrueAndTituloContainingIgnoreCaseOrActivaTrueAndArtistaContainingIgnoreCase(
            String titulo, String artista);
}
