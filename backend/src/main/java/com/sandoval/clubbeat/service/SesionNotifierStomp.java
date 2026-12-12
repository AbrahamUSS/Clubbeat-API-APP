package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.dto.EventoSesion;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Publica los avisos de la sesión en {@code /topic/sesion/{idSesion}} mediante
 * STOMP. Los eventos se emiten después del commit: si la transacción falla,
 * nadie recibe un aviso que no ocurrió.
 */
@Component
public class SesionNotifierStomp implements SesionNotifier {

    private static final Logger log = LoggerFactory.getLogger(SesionNotifierStomp.class);
    private static final String PREFIJO_TOPICO = "/topic/sesion/";

    private final SimpMessagingTemplate mensajes;

    public SesionNotifierStomp(SimpMessagingTemplate mensajes) {
        this.mensajes = mensajes;
    }

    @Override
    public void sesionActualizada(int idSesion, EstadoSesion estado) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("estado", estado == null ? null : estado.name());
        publicar(idSesion, "sesionActualizada", datos);
    }

    @Override
    public void participacionCambiada(int idSesion, String evento, int idParticipacion,
            int idUsuario) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("evento", evento);
        datos.put("idParticipacion", idParticipacion);
        datos.put("idUsuario", idUsuario);
        publicar(idSesion, "participacionCambiada", datos);
    }

    @Override
    public void propuestaActualizada(int idSesion, String evento, int idPropuesta, String estado) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("evento", evento);
        datos.put("idPropuesta", idPropuesta);
        datos.put("estado", estado);
        publicar(idSesion, "propuestaActualizada", datos);
    }

    @Override
    public void desempateActualizado(int idSesion, int idRonda, String evento) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("evento", evento);
        datos.put("idRonda", idRonda);
        publicar(idSesion, "desempateActualizado", datos);
    }

    private void publicar(int idSesion, String tipo, Map<String, Object> datos) {
        EventoSesion evento = new EventoSesion(tipo, idSesion, Instant.now(), datos);
        despuesDelCommit(() -> {
            try {
                mensajes.convertAndSend(PREFIJO_TOPICO + idSesion, evento);
            } catch (RuntimeException ex) {
                log.warn("No se pudo publicar el evento {} de la sesión {}", tipo, idSesion, ex);
            }
        });
    }

    private static void despuesDelCommit(Runnable evento) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            evento.run();
                        }
                    });
            return;
        }
        evento.run();
    }
}
