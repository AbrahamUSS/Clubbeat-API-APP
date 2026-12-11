package com.sandoval.clubbeat.security;

import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.Usuario;
import com.sandoval.clubbeat.entity.enums.RolMembresia;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.exception.CodigosError;
import com.sandoval.clubbeat.repository.MembresiaRepository;
import com.sandoval.clubbeat.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Revalida permisos contra la base en cada operación: el token solo identifica
 * al usuario y nunca es fuente de verdad para roles o membresías.
 */
@Service
public class AutorizacionService {

    private final UsuarioRepository usuarios;
    private final MembresiaRepository membresias;

    public AutorizacionService(UsuarioRepository usuarios, MembresiaRepository membresias) {
        this.usuarios = usuarios;
        this.membresias = membresias;
    }

    @Transactional(readOnly = true)
    public boolean esAdministradorGeneral(int idUsuario) {
        return usuarios.findById(idUsuario)
                .filter(Usuario::isActivo)
                .map(Usuario::isEsAdministradorGeneral)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public boolean administra(int idUsuario, int idDiscoteca) {
        Usuario usuario = usuarios.findById(idUsuario)
                .filter(Usuario::isActivo)
                .orElse(null);
        if (usuario == null) {
            return false;
        }
        if (usuario.isEsAdministradorGeneral()) {
            return true;
        }
        return membresias
                .findByUsuario_IdUsuarioAndDiscoteca_IdDiscotecaAndRol(
                        idUsuario, idDiscoteca, RolMembresia.ADMIN_DISCOTECA)
                .map(Membresia::isActiva)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public boolean tieneAcceso(int idUsuario, int idDiscoteca) {
        Usuario usuario = usuarios.findById(idUsuario)
                .filter(Usuario::isActivo)
                .orElse(null);
        if (usuario == null) {
            return false;
        }
        if (usuario.isEsAdministradorGeneral()) {
            return true;
        }
        return membresias.findByUsuario_IdUsuarioAndActivaTrue(idUsuario).stream()
                .anyMatch(membresia -> membresia.isActiva()
                        && Integer.valueOf(idDiscoteca)
                                .equals(membresia.getDiscoteca().getIdDiscoteca())
                        && membresia.getDiscoteca().isActiva());
    }

    public void exigirAdministra(int idUsuario, int idDiscoteca) {
        if (!administra(idUsuario, idDiscoteca)) {
            throw ApiException.prohibido(CodigosError.SIN_PERMISO,
                    "No tiene permiso para administrar esta discoteca.");
        }
    }

    public void exigirAcceso(int idUsuario, int idDiscoteca) {
        if (!tieneAcceso(idUsuario, idDiscoteca)) {
            throw ApiException.prohibido(CodigosError.SIN_PERMISO,
                    "No tiene acceso a esta discoteca.");
        }
    }
}
