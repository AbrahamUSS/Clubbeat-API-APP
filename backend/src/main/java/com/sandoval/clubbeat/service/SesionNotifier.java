package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.entity.enums.EstadoSesion;

/**
 * Contrato de avisos en tiempo real de sesiones y participación. En la Fase 4
 * la única implementación registra en el log; la Fase 6 añadirá WebSocket/STOMP
 * sin cambiar los servicios de negocio.
 */
public interface SesionNotifier {

    void sesionActualizada(int idSesion, EstadoSesion estado);

    void participacionCambiada(int idSesion, String evento, int idParticipacion, int idUsuario);

    void propuestaActualizada(int idSesion, String evento, int idPropuesta, String estado);

    void desempateActualizado(int idSesion, int idRonda, String evento);
}
