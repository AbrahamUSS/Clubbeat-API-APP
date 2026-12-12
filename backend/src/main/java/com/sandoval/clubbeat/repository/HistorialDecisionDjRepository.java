package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.HistorialDecisionDj;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface HistorialDecisionDjRepository extends JpaRepository<HistorialDecisionDj, Long> {

    List<HistorialDecisionDj> findByIdPropuestaOrderByFechaDecisionDesc(Integer idPropuesta);

    List<HistorialDecisionDj> findByIdSesionOrderByFechaDecisionDescIdDecisionDesc(Integer idSesion);

    /**
     * Auditoría del panel DJ con la canción y el nombre del DJ ya resueltos. Se
     * usan joins explícitos porque el historial solo guarda las claves.
     */
    @Query("""
            select d.idDecision, d.idPropuesta, c.titulo, c.artista, d.accion,
                   d.estadoAnterior, d.estadoNuevo, d.motivo, d.fechaDecision, u.nombre
            from HistorialDecisionDj d
            join Propuesta p on p.idPropuesta = d.idPropuesta
            join Cancion c on c.idCancion = p.cancion.idCancion
            join Membresia m on m.idMembresia = d.idMembresiaDj
            join Usuario u on u.idUsuario = m.usuario.idUsuario
            where d.idSesion = :idSesion
            order by d.fechaDecision desc, d.idDecision desc
            """)
    List<Object[]> historialConDj(@Param("idSesion") Integer idSesion);
}
