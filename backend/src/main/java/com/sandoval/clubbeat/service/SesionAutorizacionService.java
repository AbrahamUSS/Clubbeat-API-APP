package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.enums.EstadoParticipacion;
import com.sandoval.clubbeat.entity.enums.RolMembresia;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.exception.CodigosError;
import com.sandoval.clubbeat.repository.MembresiaRepository;
import com.sandoval.clubbeat.repository.ParticipacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de acceso comunes a la sesión. El DJ responsable se revalida contra la
 * membresía en la base; el token nunca decide por sí solo.
 */
@Service
public class SesionAutorizacionService {

    private final MembresiaRepository membresias;
    private final ParticipacionRepository participaciones;

    public SesionAutorizacionService(MembresiaRepository membresias,
            ParticipacionRepository participaciones) {
        this.membresias = membresias;
        this.participaciones = participaciones;
    }

    @Transactional(readOnly = true)
    public boolean esDjResponsable(int idUsuario, SesionMusical sesion) {
        if (sesion == null) {
            return false;
        }
        Membresia membresia = membresias.findById(sesion.getIdMembresiaDj()).orElse(null);
        if (membresia == null || membresia.getRol() != RolMembresia.DJ
                || !membresia.isActiva() || !membresia.getUsuario().isActivo()) {
            return false;
        }
        return membresia.getUsuario().getIdUsuario().intValue() == idUsuario;
    }

    public void exigirDjResponsable(int idUsuario, SesionMusical sesion, String mensaje) {
        if (!esDjResponsable(idUsuario, sesion)) {
            throw ApiException.prohibido(CodigosError.SIN_PERMISO, mensaje);
        }
    }

    @Transactional(readOnly = true)
    public boolean tieneParticipacionNoRetirada(int idUsuario, Integer idSesion) {
        return participaciones.findBySesion_IdSesionAndUsuario_IdUsuario(idSesion, idUsuario)
                .map(participacion -> participacion.getEstado() == EstadoParticipacion.ACTIVA
                        || participacion.getEstado() == EstadoParticipacion.BLOQUEADA)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public boolean tieneParticipacionActiva(int idUsuario, Integer idSesion) {
        return participaciones.findBySesion_IdSesionAndUsuario_IdUsuario(idSesion, idUsuario)
                .map(participacion -> participacion.getEstado() == EstadoParticipacion.ACTIVA)
                .orElse(false);
    }
}
