package com.sandoval.clubbeat.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cierre automático de las rondas de desempate vencidas. Se ejecuta cada cinco
 * segundos y delega en {@link DesempateService} para que el cierre sea
 * transaccional y notifique después del commit.
 */
@Component
@ConditionalOnProperty(name = "clubbeat.desempate.cierre-programado",
        havingValue = "true", matchIfMissing = true)
public class DesempateProgramado {

    private static final Logger log = LoggerFactory.getLogger(DesempateProgramado.class);

    private final DesempateService desempates;

    public DesempateProgramado(DesempateService desempates) {
        this.desempates = desempates;
    }

    @Scheduled(fixedDelayString = "${clubbeat.desempate.cierre-ms:5000}")
    public void cerrarVencidas() {
        try {
            int cerradas = desempates.cerrarVencidas();
            if (cerradas > 0) {
                log.info("Se cerraron {} ronda(s) de desempate vencida(s).", cerradas);
            }
        } catch (RuntimeException ex) {
            log.error("No se pudieron cerrar las rondas de desempate vencidas.", ex);
        }
    }
}
