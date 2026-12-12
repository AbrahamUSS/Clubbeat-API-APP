package com.sandoval.clubbeat;

import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.Usuario;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import com.sandoval.clubbeat.repository.MembresiaRepository;
import com.sandoval.clubbeat.repository.SesionMusicalRepository;
import com.sandoval.clubbeat.repository.UsuarioRepository;
import com.sandoval.clubbeat.security.JwtService;
import com.sandoval.clubbeat.service.SesionNotifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.converter.SimpleMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifica el canal en vivo de punta a punta: handshake STOMP, JWT en el frame
 * CONNECT, autorización de la suscripción y entrega del evento del panel.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class TiempoRealTests {

    @LocalServerPort
    private int puerto;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private MembresiaRepository membresias;

    @Autowired
    private SesionMusicalRepository sesiones;

    @Autowired
    private SesionNotifier notificador;

    private Integer idSesionCreada;

    @AfterEach
    void limpiarSesion() {
        if (idSesionCreada != null) {
            sesiones.deleteById(idSesionCreada);
            idSesionCreada = null;
        }
    }

    @Test
    void elPanelRecibeLosEventosDeLaSesion() throws Exception {
        Usuario demo = usuarios.findByCorreo("demo@clubbeat.local").orElseThrow();
        Membresia membresia = membresias.findByDiscoteca_IdDiscotecaAndActivaTrue(1).stream()
                .findFirst()
                .orElseThrow();
        String token = jwtService.crear(demo, List.of()).token();

        SesionMusical sesion = new SesionMusical();
        sesion.setIdDiscoteca(1);
        sesion.setIdSala(1);
        sesion.setIdMembresiaDj(membresia.getIdMembresia());
        sesion.setNombre("Tiempo real " + UUID.randomUUID().toString().substring(0, 8));
        sesion.setEstado(EstadoSesion.ACTIVA);
        sesion.setInicioProgramado(Instant.now());
        sesiones.saveAndFlush(sesion);
        idSesionCreada = sesion.getIdSesion();

        ThreadPoolTaskScheduler planificador = new ThreadPoolTaskScheduler();
        planificador.setPoolSize(1);
        planificador.setThreadNamePrefix("clubbeat-stomp-test-");
        planificador.initialize();

        WebSocketStompClient cliente = new WebSocketStompClient(new StandardWebSocketClient());
        cliente.setMessageConverter(new SimpleMessageConverter());
        cliente.setTaskScheduler(planificador);
        cliente.start();

        StompSession conexion = null;
        try {
            StompHeaders cabeceras = new StompHeaders();
            cabeceras.add(HttpHeaders.AUTHORIZATION, "Bearer " + token);

            conexion = cliente.connectAsync(
                    "ws://localhost:" + puerto + "/ws",
                    new WebSocketHttpHeaders(),
                    cabeceras,
                    new StompSessionHandlerAdapter() {
                    }).get(10, TimeUnit.SECONDS);

            BlockingQueue<byte[]> recibidos = new LinkedBlockingQueue<>();
            conexion.subscribe("/topic/sesion/" + idSesionCreada, new StompFrameHandler() {
                @Override
                public Type getPayloadType(StompHeaders headers) {
                    return byte[].class;
                }

                @Override
                public void handleFrame(StompHeaders headers, Object payload) {
                    recibidos.add((byte[]) payload);
                }
            });

            // El SUBSCRIBE viaja de forma asíncrona; se da un margen breve antes de publicar.
            Thread.sleep(500);
            notificador.desempateActualizado(idSesionCreada, 7, "desempateAbierto");

            byte[] mensaje = recibidos.poll(5, TimeUnit.SECONDS);
            assertNotNull(mensaje, "El panel debió recibir el evento en vivo.");
            String texto = new String(mensaje, StandardCharsets.UTF_8);
            assertTrue(texto.contains("\"tipo\":\"desempateActualizado\""), texto);
            assertTrue(texto.contains("\"idSesion\":" + idSesionCreada), texto);
            assertTrue(texto.contains("\"idRonda\":7"), texto);
            assertTrue(texto.contains("\"evento\":\"desempateAbierto\""), texto);
        } finally {
            if (conexion != null && conexion.isConnected()) {
                conexion.disconnect();
            }
            cliente.stop();
            planificador.shutdown();
        }
    }
}
