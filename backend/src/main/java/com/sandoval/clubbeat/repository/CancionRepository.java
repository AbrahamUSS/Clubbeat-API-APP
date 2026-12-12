package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Cancion;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CancionRepository extends JpaRepository<Cancion, Integer> {

    /**
     * Búsqueda por título o artista. El texto nunca es nulo aquí: PostgreSQL
     * no puede inferir el tipo de un parámetro nulo en {@code lower(?)}. El
     * límite lo aplica el servicio (máximo 100).
     */
    @Query("""
            select c from Cancion c
            where c.activa = true
              and (lower(c.titulo) like lower(concat('%', :texto, '%'))
                   or lower(c.artista) like lower(concat('%', :texto, '%')))
            order by c.titulo asc, c.artista asc
            """)
    List<Cancion> buscar(@Param("texto") String texto, Pageable limite);

    /** Catálogo sin filtro, usado cuando la búsqueda llega sin texto. */
    @Query("""
            select c from Cancion c
            where c.activa = true
            order by c.titulo asc, c.artista asc
            """)
    List<Cancion> listar(Pageable limite);

    /** Deduplicación del legado: mismo título, artista y versión sin distinguir mayúsculas. */
    Optional<Cancion> findFirstByTituloIgnoreCaseAndArtistaIgnoreCaseAndVersionIgnoreCase(
            String titulo, String artista, String version);
}
