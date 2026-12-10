package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.HistorialDecisionDj;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialDecisionDjRepository extends JpaRepository<HistorialDecisionDj, Long> {

    List<HistorialDecisionDj> findByIdPropuestaOrderByFechaDecisionDesc(Integer idPropuesta);

    List<HistorialDecisionDj> findByIdSesionOrderByFechaDecisionDesc(Integer idSesion);
}
