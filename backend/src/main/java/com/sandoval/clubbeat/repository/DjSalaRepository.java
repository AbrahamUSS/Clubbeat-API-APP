package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.DjSala;
import com.sandoval.clubbeat.entity.enums.RolMembresia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DjSalaRepository extends JpaRepository<DjSala, Integer> {

    Optional<DjSala> findBySala_IdSalaAndActivaTrue(Integer idSala);

    Optional<DjSala> findBySala_IdSalaAndMembresiaDj_IdMembresia(Integer idSala, Integer idMembresia);

    List<DjSala> findByMembresiaDj_IdMembresiaAndActivaTrue(Integer idMembresia);

    List<DjSala> findBySala_IdSala(Integer idSala);

    List<DjSala> findBySala_Discoteca_IdDiscotecaAndActivaTrue(Integer idDiscoteca);

    @Query("""
            select ds
            from DjSala ds
            join fetch ds.sala s
            join fetch s.discoteca d
            join fetch ds.membresiaDj m
            join fetch m.usuario u
            where ds.activa = true
              and m.rol = :rol
              and m.activa = true
              and u.idUsuario = :idUsuario
              and u.activo = true
              and d.activa = true
              and s.activa = true
            order by d.nombre, s.nombre
            """)
    List<DjSala> findSalasActivasDelDj(
            @Param("idUsuario") Integer idUsuario, @Param("rol") RolMembresia rol);

    boolean existsBySala_IdSalaAndMembresiaDj_IdMembresiaAndActivaTrue(
            Integer idSala, Integer idMembresia);
}
