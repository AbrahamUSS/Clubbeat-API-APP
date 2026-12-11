package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.DesempateRonda;
import com.sandoval.clubbeat.entity.enums.EstadoRonda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DesempateRondaRepository extends JpaRepository<DesempateRonda, Integer> {

    Optional<DesempateRonda> findBySesion_IdSesionAndEstado(Integer idSesion, EstadoRonda estado);

    List<DesempateRonda> findBySesion_IdSesionOrderByFechaAperturaDesc(Integer idSesion);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update DesempateRonda r
            set r.estado = :cerrada, r.fechaCierre = :ahora
            where r.sesion.idSesion = :idSesion and r.estado = :abierta
            """)
    int cerrarAbiertas(@Param("idSesion") Integer idSesion,
            @Param("ahora") Instant ahora,
            @Param("abierta") EstadoRonda abierta,
            @Param("cerrada") EstadoRonda cerrada);
}
