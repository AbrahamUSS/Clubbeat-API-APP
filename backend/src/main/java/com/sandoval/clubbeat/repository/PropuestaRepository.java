package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Propuesta;
import com.sandoval.clubbeat.entity.enums.EstadoPropuesta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PropuestaRepository extends JpaRepository<Propuesta, Integer> {

    List<Propuesta> findByIdSesionOrderByFechaPropuestaAsc(Integer idSesion);

    List<Propuesta> findByIdSesionAndEstado(Integer idSesion, EstadoPropuesta estado);

    Optional<Propuesta> findByIdSesionAndCancion_IdCancion(Integer idSesion, Integer idCancion);

    long countByIdSesionAndIdParticipacion(Integer idSesion, Integer idParticipacion);

    boolean existsByIdSesionAndCancion_IdCancion(Integer idSesion, Integer idCancion);
}
