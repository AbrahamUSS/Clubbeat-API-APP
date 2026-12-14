import 'dart:convert';

import 'package:flutter_secure_storage/flutter_secure_storage.dart';

import '../models/auth_models.dart';

/// Guarda el token y el perfil en el almacenamiento seguro del dispositivo.
///
/// Mantiene una copia en memoria para que el interceptor HTTP no tenga que
/// esperar una lectura del almacenamiento en cada petición.
class SessionStorage {
  SessionStorage({FlutterSecureStorage? almacen})
      : _almacen = almacen ?? const FlutterSecureStorage();

  static const _claveToken = 'clubbeat.token';
  static const _claveExpira = 'clubbeat.expira';
  static const _claveUsuario = 'clubbeat.usuario';

  final FlutterSecureStorage _almacen;

  String? _token;
  DateTime? _expira;
  Usuario? _usuario;
  bool _cargado = false;

  String? get token => _token;

  DateTime? get expira => _expira;

  Usuario? get usuario => _usuario;

  bool get tieneSesion => (_token ?? '').isNotEmpty;

  Future<void> cargar() async {
    if (_cargado) return;
    _token = await _almacen.read(key: _claveToken);
    final expiraTexto = await _almacen.read(key: _claveExpira);
    _expira = expiraTexto == null ? null : DateTime.tryParse(expiraTexto);
    final usuarioTexto = await _almacen.read(key: _claveUsuario);
    if (usuarioTexto != null && usuarioTexto.isNotEmpty) {
      final datos = jsonDecode(usuarioTexto);
      if (datos is Map<String, dynamic>) {
        _usuario = Usuario.desdeJson(datos);
      } else if (datos is Map) {
        _usuario = Usuario.desdeJson(datos.cast<String, dynamic>());
      }
    }
    _cargado = true;
  }

  Future<void> guardar(SesionAuth sesion) async {
    _token = sesion.token;
    _expira = sesion.expira;
    _usuario = sesion.usuario;
    _cargado = true;
    await _almacen.write(key: _claveToken, value: sesion.token);
    if (sesion.expira != null) {
      await _almacen.write(
        key: _claveExpira,
        value: sesion.expira!.toUtc().toIso8601String(),
      );
    }
    await _almacen.write(
      key: _claveUsuario,
      value: jsonEncode(sesion.usuario.aJson()),
    );
  }

  Future<void> actualizarUsuario(Usuario usuario) async {
    _usuario = usuario;
    await _almacen.write(
      key: _claveUsuario,
      value: jsonEncode(usuario.aJson()),
    );
  }

  Future<void> limpiar() async {
    _token = null;
    _expira = null;
    _usuario = null;
    _cargado = true;
    await _almacen.delete(key: _claveToken);
    await _almacen.delete(key: _claveExpira);
    await _almacen.delete(key: _claveUsuario);
  }
}
