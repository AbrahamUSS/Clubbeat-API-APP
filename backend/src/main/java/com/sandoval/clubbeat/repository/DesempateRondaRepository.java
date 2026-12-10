package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.DesempateRonda;
import com.sandoval.clubbeat.entity.enums.EstadoRonda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DesempateRondaRepository extends JpaRepository<DesempateRonda, Integer> {

    Optional<DesempateRonda> findBySesion_IdSesionAndEstado(Integer idSesion, EstadoRonda estado);

    List<DesempateRonda> findBySesion_IdSesionOrderByFechaAperturaDesc(Integer idSesion);
}
