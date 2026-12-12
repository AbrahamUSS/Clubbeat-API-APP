package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Voto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VotoRepository extends JpaRepository<Voto, Long> {

    long countByIdPropuesta(Integer idPropuesta);

    Optional<Voto> findByIdPropuestaAndIdParticipacion(Integer idPropuesta, Integer idParticipacion);

    boolean existsByIdPropuestaAndIdParticipacion(Integer idPropuesta, Integer idParticipacion);

    List<Voto> findByIdSesion(Integer idSesion);

    /** Total de votos por propuesta en la sesión, para armar el ranking. */
    @Query("""
            select v.idPropuesta, count(v)
            from Voto v
            where v.idSesion = :idSesion
            group by v.idPropuesta
            """)
    List<Object[]> contarPorPropuesta(@Param("idSesion") Integer idSesion);

    /** Propuestas que el usuario votó en la sesión (a través de su participación). */
    @Query("""
            select v.idPropuesta from Voto v, Participacion p
            where p.idParticipacion = v.idParticipacion
              and p.sesion.idSesion = v.idSesion
              and v.idSesion = :idSesion
              and p.usuario.idUsuario = :idUsuario
            """)
    List<Integer> idsVotadosPorUsuario(
            @Param("idSesion") Integer idSesion, @Param("idUsuario") Integer idUsuario);
}
