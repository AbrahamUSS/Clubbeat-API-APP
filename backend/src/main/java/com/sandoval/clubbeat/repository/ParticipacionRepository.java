package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Participacion;
import com.sandoval.clubbeat.entity.enums.EstadoParticipacion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ParticipacionRepository extends JpaRepository<Participacion, Integer> {

    Optional<Participacion> findBySesion_IdSesionAndUsuario_IdUsuario(
            Integer idSesion, Integer idUsuario);

    Optional<Participacion> findByIdParticipacionAndSesion_IdSesion(
            Integer idParticipacion, Integer idSesion);

    List<Participacion> findBySesion_IdSesionAndEstado(
            Integer idSesion, EstadoParticipacion estado);

    List<Participacion> findBySesion_IdSesionOrderByFechaIngresoAsc(Integer idSesion);

    /** Listado del panel con el usuario ya cargado (evita N+1 al mapear el nombre). */
    @EntityGraph(attributePaths = "usuario")
    @Query("""
            select p from Participacion p
            where p.sesion.idSesion = :idSesion
            order by p.fechaIngreso asc, p.idParticipacion asc
            """)
    List<Participacion> listarConUsuario(@Param("idSesion") Integer idSesion);

    /** Serializa ingreso, salida y bloqueo de una misma participación. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select p from Participacion p
            where p.sesion.idSesion = :idSesion and p.usuario.idUsuario = :idUsuario
            """)
    Optional<Participacion> buscarParaActualizar(
            @Param("idSesion") Integer idSesion, @Param("idUsuario") Integer idUsuario);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select p from Participacion p
            where p.idParticipacion = :idParticipacion and p.sesion.idSesion = :idSesion
            """)
    Optional<Participacion> buscarPorIdParaActualizar(
            @Param("idParticipacion") Integer idParticipacion,
            @Param("idSesion") Integer idSesion);

    long countBySesion_IdSesionAndEstado(Integer idSesion, EstadoParticipacion estado);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Participacion p
            set p.estado = :retirada, p.fechaSalida = :ahora
            where p.sesion.idSesion = :idSesion and p.estado = :activa
            """)
    int retirarActivas(@Param("idSesion") Integer idSesion,
            @Param("ahora") Instant ahora,
            @Param("activa") EstadoParticipacion activa,
            @Param("retirada") EstadoParticipacion retirada);
}
