import 'dart:async';
import 'dart:convert';

import 'package:stomp_dart_client/stomp_dart_client.dart';

import '../config/app_config.dart';
import '../models/desempate_models.dart';

/// Canal en vivo de una sesión.
///
/// Se conecta por STOMP a `/ws`, envía el JWT en el frame `CONNECT` y escucha
/// `/topic/sesion/{idSesion}`. Si el servidor no responde, la pantalla puede
/// usar `refrescarCada` como respaldo de polling.
class SesionRealtime {
  SesionRealtime({required this.idSesion, required this.token});

  final int idSesion;
  final String token;

  final _eventos = StreamController<EventoSesion>.broadcast();
  final _conexion = StreamController<bool>.broadcast();
  StompClient? _cliente;
  bool _conectado = false;
  bool _cerrado = false;

  Stream<EventoSesion> get eventos => _eventos.stream;

  Stream<bool> get conexion => _conexion.stream;

  bool get conectado => _conectado;

  void conectar() {
    if (_cliente != null || _cerrado) return;
    late final StompClient cliente;
    cliente = StompClient(
      config: StompConfig(
        url: AppConfig.webSocketUrl,
        stompConnectHeaders: {'Authorization': 'Bearer $token'},
        reconnectDelay: const Duration(seconds: 5),
        heartbeatOutgoing: const Duration(seconds: 10),
        heartbeatIncoming: const Duration(seconds: 10),
        connectionTimeout: const Duration(seconds: 12),
        onConnect: (frame) {
          _conectado = true;
          _conexion.add(true);
          cliente.subscribe(
            destination: '/topic/sesion/$idSesion',
            callback: (mensaje) {
              if (mensaje.body == null) return;
              try {
                final datos = jsonDecode(mensaje.body!);
                if (datos is Map<String, dynamic>) {
                  _eventos.add(EventoSesion.desdeJson(datos));
                } else if (datos is Map) {
                  _eventos.add(
                    EventoSesion.desdeJson(datos.cast<String, dynamic>()),
                  );
                }
              } catch (_) {
                // Un evento malformado no debe tumbar el canal.
              }
            },
          );
        },
        onDisconnect: (frame) {
          _conectado = false;
          _conexion.add(false);
        },
        onWebSocketError: (error) {
          _conectado = false;
          _conexion.add(false);
        },
        onWebSocketDone: () {
          _conectado = false;
          _conexion.add(false);
        },
      ),
    );
    _cliente = cliente;
    cliente.activate();
  }

  Future<void> desconectar() async {
    _cerrado = true;
    _conectado = false;
    _cliente?.deactivate();
    _cliente = null;
    await _eventos.close();
    await _conexion.close();
  }
}

/// Ejecuta [accion] cada [intervalo] mientras no se cancele la suscripción.
/// Es el plan B cuando el WebSocket no está disponible.
Stream<void> refrescarCada(Duration intervalo) {
  return Stream<void>.periodic(intervalo);
}
