package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Propuesta;
import com.sandoval.clubbeat.entity.enums.EstadoPropuesta;
import com.sandoval.clubbeat.entity.enums.EstadoVotacion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PropuestaRepository extends JpaRepository<Propuesta, Integer> {

    List<Propuesta> findByIdSesionOrderByFechaPropuestaAsc(Integer idSesion);

    List<Propuesta> findByIdSesionAndEstado(Integer idSesion, EstadoPropuesta estado);

    Optional<Propuesta> findByIdSesionAndCancion_IdCancion(Integer idSesion, Integer idCancion);

    long countByIdSesionAndIdParticipacion(Integer idSesion, Integer idParticipacion);

    long countByIdSesionAndEstadoIn(Integer idSesion, Collection<EstadoPropuesta> estados);

    boolean existsByIdSesionAndCancion_IdCancion(Integer idSesion, Integer idCancion);

    /** Última propuesta del participante para aplicar el intervalo mínimo. */
    Optional<Propuesta> findFirstByIdSesionAndIdParticipacionOrderByFechaPropuestaDesc(
            Integer idSesion, Integer idParticipacion);

    /** Ranking con la canción ya cargada (evita N+1 al proyectar título y artista). */
    @EntityGraph(attributePaths = "cancion")
    @Query("""
            select p from Propuesta p
            where p.idSesion = :idSesion
            order by p.fechaPropuesta asc, p.idPropuesta asc
            """)
    List<Propuesta> listarConCancion(@Param("idSesion") Integer idSesion);

    /** Candidatas naturales de un desempate: aprobadas y todavía votables. */
    @EntityGraph(attributePaths = "cancion")
    List<Propuesta> findByIdSesionAndEstadoAndEstadoVotacionOrderByFechaPropuestaAscIdPropuestaAsc(
            Integer idSesion, EstadoPropuesta estado, EstadoVotacion estadoVotacion);

    /** La propuesta que estaba sonando al cerrar queda como reproducida. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Propuesta p
            set p.estado = :reproducida, p.estadoVotacion = :votacionCerrada
            where p.idSesion = :idSesion and p.estado = :reproduciendose
            """)
    int cerrarEnReproduccion(@Param("idSesion") Integer idSesion,
            @Param("reproduciendose") EstadoPropuesta reproduciendose,
            @Param("reproducida") EstadoPropuesta reproducida,
            @Param("votacionCerrada") EstadoVotacion votacionCerrada);

    /** El resto de propuestas abiertas se cierra sin llegar a reproducirse. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Propuesta p
            set p.estado = :cerrada, p.estadoVotacion = :votacionCerrada
            where p.idSesion = :idSesion and p.estado in :estados
            """)
    int cerrarAbiertas(@Param("idSesion") Integer idSesion,
            @Param("estados") Collection<EstadoPropuesta> estados,
            @Param("cerrada") EstadoPropuesta cerrada,
            @Param("votacionCerrada") EstadoVotacion votacionCerrada);
}
