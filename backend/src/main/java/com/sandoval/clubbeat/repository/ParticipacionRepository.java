package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Participacion;
import com.sandoval.clubbeat.entity.enums.EstadoParticipacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParticipacionRepository extends JpaRepository<Participacion, Integer> {

    Optional<Participacion> findBySesion_IdSesionAndUsuario_IdUsuario(
            Integer idSesion, Integer idUsuario);

    List<Participacion> findBySesion_IdSesionAndEstado(
            Integer idSesion, EstadoParticipacion estado);

    long countBySesion_IdSesionAndEstado(Integer idSesion, EstadoParticipacion estado);
}
