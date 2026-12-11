package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SesionMusicalRepository extends JpaRepository<SesionMusical, Integer> {

    List<SesionMusical> findByEstadoOrderByInicioProgramadoAsc(EstadoSesion estado);

    List<SesionMusical> findByIdDiscotecaOrderByInicioProgramadoDesc(Integer idDiscoteca);

    List<SesionMusical> findByIdDiscotecaOrderByInicioProgramadoDescIdSesionDesc(Integer idDiscoteca);

    long countByIdSalaAndEstadoIn(Integer idSala, List<EstadoSesion> estados);

    boolean existsByIdSalaAndEstadoIn(Integer idSala, List<EstadoSesion> estados);

    List<SesionMusical> findByIdSalaAndEstadoIn(Integer idSala, List<EstadoSesion> estados);

    Optional<SesionMusical> findByIdSesionAndIdDiscoteca(Integer idSesion, Integer idDiscoteca);

    Optional<SesionMusical> findFirstByIdSalaAndEstadoInOrderByInicioProgramadoDesc(
            Integer idSala, List<EstadoSesion> estados);

    /** Serializa abrir/pausar/reanudar/cerrar/cancelar por sesion. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SesionMusical s where s.idSesion = :idSesion")
    Optional<SesionMusical> findByIdForUpdate(@Param("idSesion") Integer idSesion);

    /** Canje del codigo: bloquea la sesion para serializar los ingresos. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select s from SesionMusical s
            where s.hashCodigoAcceso = :hash
              and s.expiracionCodigoAcceso > :ahora
            """)
    Optional<SesionMusical> buscarPorCodigoVigente(
            @Param("hash") byte[] hash, @Param("ahora") Instant ahora);
}
