package com.sandoval.clubbeat.config;

import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.repository.SesionMusicalRepository;
import com.sandoval.clubbeat.security.AutorizacionService;
import com.sandoval.clubbeat.security.JwtService;
import com.sandoval.clubbeat.security.PrincipalClubBeat;
import com.sandoval.clubbeat.service.SesionAutorizacionService;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.List;

/**
 * WebSocket/STOMP para el panel en vivo. El cliente envía el JWT en la cabecera
 * nativa {@code Authorization} del frame CONNECT y solo puede suscribirse a la
 * sesión a la que tiene acceso; el permiso se revalida contra la base.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private static final String PREFIJO_TOPICO = "/topic/sesion/";

    private final JwtService jwtService;
    private final SesionMusicalRepository sesiones;
    private final SesionAutorizacionService autorizacionSesion;
    private final AutorizacionService autorizacion;

    public WebSocketConfig(JwtService jwtService, SesionMusicalRepository sesiones,
            SesionAutorizacionService autorizacionSesion, AutorizacionService autorizacion) {
        this.jwtService = jwtService;
        this.sesiones = sesiones;
        this.autorizacionSesion = autorizacionSesion;
        this.autorizacion = autorizacion;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOriginPatterns("*");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor acceso = MessageHeaderAccessor.getAccessor(
                        message, StompHeaderAccessor.class);
                if (acceso == null || acceso.getCommand() == null) {
                    return message;
                }
                if (StompCommand.CONNECT == acceso.getCommand()) {
                    autenticar(acceso);
                } else if (StompCommand.SUBSCRIBE == acceso.getCommand()) {
                    autorizarSuscripcion(acceso);
                }
                return message;
            }
        });
    }

    private void autenticar(StompHeaderAccessor acceso) {
        String cabecera = acceso.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera == null || cabecera.isBlank()) {
            throw new MessagingException("El frame CONNECT requiere la cabecera Authorization.");
        }
        String token = cabecera.regionMatches(true, 0, "Bearer ", 0, 7)
                ? cabecera.substring(7).trim()
                : cabecera.trim();

        PrincipalClubBeat principal;
        try {
            principal = jwtService.validar(token);
        } catch (RuntimeException ex) {
            throw new MessagingException("El token del WebSocket es inválido o ha expirado.", ex);
        }

        UsernamePasswordAuthenticationToken autenticacion =
                new UsernamePasswordAuthenticationToken(principal, null,
                        List.of(new SimpleGrantedAuthority("ROLE_USUARIO")));
        acceso.setUser(autenticacion);
    }

    private void autorizarSuscripcion(StompHeaderAccessor acceso) {
        String destino = acceso.getDestination();
        if (destino == null || !destino.startsWith(PREFIJO_TOPICO)) {
            throw new AccessDeniedException("Solo se permite suscribirse a /topic/sesion/{id}.");
        }

        int idSesion;
        try {
            idSesion = Integer.parseInt(destino.substring(PREFIJO_TOPICO.length()));
        } catch (RuntimeException ex) {
            throw new AccessDeniedException("La suscripción no apunta a una sesión válida.");
        }

        PrincipalClubBeat principal = principalDe(acceso);
        SesionMusical sesion = sesiones.findById(idSesion)
                .orElseThrow(() -> new AccessDeniedException("La sesión no existe."));

        boolean autorizado = autorizacionSesion.esDjResponsable(principal.idUsuario(), sesion)
                || autorizacion.administra(principal.idUsuario(), sesion.getIdDiscoteca())
                || autorizacionSesion.tieneParticipacionNoRetirada(principal.idUsuario(), idSesion);
        if (!autorizado) {
            throw new AccessDeniedException(
                    "No tiene acceso al canal en vivo de esta sesión.");
        }
    }

    private static PrincipalClubBeat principalDe(StompHeaderAccessor acceso) {
        if (acceso.getUser() instanceof UsernamePasswordAuthenticationToken autenticacion
                && autenticacion.getPrincipal() instanceof PrincipalClubBeat principal) {
            return principal;
        }
        throw new AccessDeniedException("La conexión no está autenticada.");
    }
}
