package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.enums.RolMembresia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MembresiaRepository extends JpaRepository<Membresia, Integer> {

    Optional<Membresia> findByUsuario_IdUsuarioAndDiscoteca_IdDiscotecaAndRol(
            Integer idUsuario, Integer idDiscoteca, RolMembresia rol);

    Optional<Membresia> findFirstByUsuario_IdUsuarioAndDiscoteca_IdDiscotecaAndRolAndActivaTrueOrderByIdMembresiaDesc(
            Integer idUsuario, Integer idDiscoteca, RolMembresia rol);

    List<Membresia> findByUsuario_IdUsuarioAndActivaTrue(Integer idUsuario);

    List<Membresia> findByDiscoteca_IdDiscotecaAndActivaTrue(Integer idDiscoteca);

    List<Membresia> findByDiscoteca_IdDiscotecaAndRolAndActivaTrue(
            Integer idDiscoteca, RolMembresia rol);

    List<Membresia> findByUsuario_IdUsuarioAndActivaTrueAndDiscoteca_ActivaTrueOrderByDiscoteca_NombreAsc(
            Integer idUsuario);

    boolean existsByUsuario_IdUsuarioAndDiscoteca_IdDiscotecaAndRol(
            Integer idUsuario, Integer idDiscoteca, RolMembresia rol);
}
