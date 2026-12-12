package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.dto.CancionCreadaResponse;
import com.sandoval.clubbeat.dto.CancionDto;
import com.sandoval.clubbeat.dto.CrearCancionRequest;
import com.sandoval.clubbeat.entity.Cancion;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.exception.CodigosError;
import com.sandoval.clubbeat.repository.CancionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CancionService {

    private static final int LIMITE_POR_DEFECTO = 30;
    private static final int LIMITE_MAXIMO = 100;

    private final CancionRepository canciones;

    public CancionService(CancionRepository canciones) {
        this.canciones = canciones;
    }

    @Transactional(readOnly = true)
    public List<CancionDto> buscar(String texto, Integer limite) {
        String filtro = texto == null || texto.isBlank() ? null : texto.trim();
        int maximo = limite == null || limite < 1
                ? LIMITE_POR_DEFECTO
                : Math.min(limite, LIMITE_MAXIMO);

        return (filtro == null
                ? canciones.listar(PageRequest.of(0, maximo))
                : canciones.buscar(filtro, PageRequest.of(0, maximo))).stream()
                .map(CancionService::aDto)
                .toList();
    }

    /**
     * Alta con deduplicación del legado: mismo título, artista y versión
     * (sin distinguir mayúsculas) devuelve la canción existente con
     * {@code esNueva=false}.
     */
    @Transactional
    public CancionCreadaResponse crear(CrearCancionRequest peticion) {
        String titulo = recortar(peticion == null ? null : peticion.titulo());
        String artista = recortar(peticion == null ? null : peticion.artista());
        if (titulo == null || artista == null || titulo.isEmpty() || artista.isEmpty()) {
            throw ApiException.solicitudInvalida(CodigosError.CANCION_INVALIDA,
                    "Título y artista son obligatorios.");
        }

        String version = recortar(peticion.version());
        if (version == null || version.isEmpty()) {
            version = "Original";
        }

        Integer duracion = peticion.duracionSegundos();
        if (duracion != null && duracion <= 0) {
            throw ApiException.solicitudInvalida(CodigosError.CANCION_DATOS_INVALIDOS,
                    "La duración debe ser mayor que cero.");
        }

        Cancion existente = canciones
                .findFirstByTituloIgnoreCaseAndArtistaIgnoreCaseAndVersionIgnoreCase(
                        titulo, artista, version)
                .orElse(null);
        if (existente != null) {
            return new CancionCreadaResponse(existente.getIdCancion(), false);
        }

        Cancion cancion = new Cancion();
        cancion.setTitulo(titulo);
        cancion.setArtista(artista);
        cancion.setVersion(version);
        cancion.setGenero(recortar(peticion.genero()));
        cancion.setDuracionSegundos(duracion);
        cancion.setActiva(true);
        canciones.saveAndFlush(cancion);

        return new CancionCreadaResponse(cancion.getIdCancion(), true);
    }

    private static CancionDto aDto(Cancion cancion) {
        return new CancionDto(cancion.getIdCancion(), cancion.getTitulo(),
                cancion.getArtista(), cancion.getVersion(), cancion.getGenero(),
                cancion.getDuracionSegundos());
    }

    private static String recortar(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }
}
