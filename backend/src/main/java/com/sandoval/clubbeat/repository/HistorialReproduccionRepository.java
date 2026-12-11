package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.HistorialReproduccion;
import com.sandoval.clubbeat.entity.enums.ResultadoReproduccion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface HistorialReproduccionRepository
        extends JpaRepository<HistorialReproduccion, Long> {

    List<HistorialReproduccion> findByIdSesionOrderByFechaInicioDesc(Integer idSesion);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update HistorialReproduccion h
            set h.fechaFin = :ahora, h.resultado = :completada
            where h.idSesion = :idSesion and h.resultado = :enCurso
            """)
    int cerrarEnCurso(@Param("idSesion") Integer idSesion,
            @Param("ahora") Instant ahora,
            @Param("enCurso") ResultadoReproduccion enCurso,
            @Param("completada") ResultadoReproduccion completada);
}
