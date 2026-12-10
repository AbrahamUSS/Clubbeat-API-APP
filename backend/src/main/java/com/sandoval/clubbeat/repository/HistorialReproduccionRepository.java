package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.HistorialReproduccion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HistorialReproduccionRepository extends JpaRepository<HistorialReproduccion, Long> {

    List<HistorialReproduccion> findByIdSesionOrderByFechaInicioDesc(Integer idSesion);

    Optional<HistorialReproduccion> findByFechaFinIsNull();
}
