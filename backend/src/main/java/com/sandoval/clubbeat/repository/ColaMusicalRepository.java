package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.ColaMusical;
import com.sandoval.clubbeat.entity.enums.EstadoCola;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ColaMusicalRepository extends JpaRepository<ColaMusical, Integer> {

    List<ColaMusical> findByIdSesionOrderByOrdenAsc(Integer idSesion);

    Optional<ColaMusical> findFirstByIdSesionAndEstadoOrderByOrdenAsc(
            Integer idSesion, EstadoCola estado);

    Optional<ColaMusical> findByIdPropuesta(Integer idPropuesta);

    Optional<ColaMusical> findFirstByIdSesionOrderByOrdenDesc(Integer idSesion);

    long countByIdSesionAndEstado(Integer idSesion, EstadoCola estado);

    /** Orden siguiente de la cola; la cola se construye con ENCOLAR. */
    @Query("select coalesce(max(c.orden), 0) from ColaMusical c where c.idSesion = :idSesion")
    Integer ultimoOrden(@Param("idSesion") Integer idSesion);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ColaMusical c
            set c.estado = :reproducida
            where c.idSesion = :idSesion and c.estado = :reproduciendo
            """)
    int marcarReproducidas(@Param("idSesion") Integer idSesion,
            @Param("reproduciendo") EstadoCola reproduciendo,
            @Param("reproducida") EstadoCola reproducida);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ColaMusical c
            set c.estado = :retirada
            where c.idSesion = :idSesion and c.estado = :enEspera
            """)
    int retirarEnEspera(@Param("idSesion") Integer idSesion,
            @Param("enEspera") EstadoCola enEspera,
            @Param("retirada") EstadoCola retirada);
}
