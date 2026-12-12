package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Notificador no-op de la Fase 4. Los eventos se emiten después del commit:
 * si la transacción falla, nadie recibe un aviso que no ocurrió.
 */
@Component
public class SesionNotifierNoop implements SesionNotifier {

    private static final Logger log = LoggerFactory.getLogger(SesionNotifierNoop.class);

    @Override
    public void sesionActualizada(int idSesion, EstadoSesion estado) {
        despuesDelCommit(() -> log.info("Sesión {} actualizada a {}", idSesion, estado));
    }

    @Override
    public void participacionCambiada(int idSesion, String evento, int idParticipacion,
            int idUsuario) {
        despuesDelCommit(() -> log.info(
                "Participación de la sesión {}: {} (participación={}, usuario={})",
                idSesion, evento, idParticipacion, idUsuario));
    }

    @Override
    public void propuestaActualizada(int idSesion, String evento, int idPropuesta, String estado) {
        despuesDelCommit(() -> log.info(
                "Propuesta de la sesión {}: {} (propuesta={}, estado={})",
                idSesion, evento, idPropuesta, estado));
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
