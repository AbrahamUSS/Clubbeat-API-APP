import 'dart:async';

import 'package:flutter/foundation.dart';

import '../core/api_client.dart';
import '../core/api_exception.dart';
import '../models/auth_models.dart';
import '../services/auth_service.dart';
import '../services/session_storage.dart';

enum EstadoAuth { inicial, autenticado, noAutenticado }

class AuthState extends ChangeNotifier {
  AuthState({
    required AuthService servicio,
    required SessionStorage almacen,
    required ApiClient api,
  })  : _servicio = servicio,
        _almacen = almacen,
        _api = api;

  final AuthService _servicio;
  final SessionStorage _almacen;
  final ApiClient _api;

  EstadoAuth _estado = EstadoAuth.inicial;
  Usuario? _usuario;
  DateTime? _expira;
  String? _error;
  String? _aviso;
  bool _ocupado = false;

  EstadoAuth get estado => _estado;

  Usuario? get usuario => _usuario;

  DateTime? get expira => _expira;

  String? get error => _error;

  String? get aviso => _aviso;

  bool get ocupado => _ocupado;

  bool get autenticado => _estado == EstadoAuth.autenticado && _usuario != null;

  String? get token => _almacen.token;

  Future<void> inicializar() async {
    await _almacen.cargar();
    if (!_almacen.tieneSesion) {
      _estado = EstadoAuth.noAutenticado;
      notifyListeners();
      return;
    }
    _usuario = _almacen.usuario;
    _expira = _almacen.expira;
    try {
      final perfil = await _servicio.perfil();
      if (!perfil.activo) {
        await _cerrarSesionLocal();
        _aviso = 'La cuenta ya no está disponible.';
        return;
      }
      _usuario = perfil.usuario;
      await _almacen.actualizarUsuario(perfil.usuario);
      _api.reiniciarAviso();
      _estado = EstadoAuth.autenticado;
    } on ApiException catch (error) {
      if (error.esNoAutorizado) {
        await _cerrarSesionLocal();
        _aviso = 'La sesión expiró. Vuelve a iniciar sesión.';
      } else {
        // Sin conexión: se conserva el perfil guardado para permitir reintentar.
        _estado = _usuario == null ? EstadoAuth.noAutenticado : EstadoAuth.autenticado;
        _error = error.mensaje;
      }
    } finally {
      notifyListeners();
    }
  }

  Future<bool> login(String correo, String contrasena) async {
    return _autenticar(() => _servicio.login(correo, contrasena));
  }

  Future<bool> registrar(String nombre, String correo, String contrasena) async {
    return _autenticar(() => _servicio.registro(nombre, correo, contrasena));
  }

  Future<bool> _autenticar(Future<SesionAuth> Function() operacion) async {
    _ocupado = true;
    _error = null;
    _aviso = null;
    notifyListeners();
    try {
      final sesion = await operacion();
      await _almacen.guardar(sesion);
      _usuario = sesion.usuario;
      _expira = sesion.expira;
      _api.reiniciarAviso();
      _estado = EstadoAuth.autenticado;
      return true;
    } on ApiException catch (error) {
      _error = error.mensaje;
      return false;
    } catch (_) {
      _error = 'No se pudo iniciar sesión. Inténtalo de nuevo.';
      return false;
    } finally {
      _ocupado = false;
      notifyListeners();
    }
  }

  Future<void> refrescarPerfil() async {
    if (!_almacen.tieneSesion) return;
    try {
      final perfil = await _servicio.perfil();
      _usuario = perfil.usuario;
      await _almacen.actualizarUsuario(perfil.usuario);
      notifyListeners();
    } on ApiException catch (error) {
      _error = error.mensaje;
      notifyListeners();
    }
  }

  Future<void> logout() async {
    await _cerrarSesionLocal();
    _aviso = null;
    notifyListeners();
  }

  /// La llama el interceptor cuando cualquier petición responde 401.
  void expirarSesion() {
    if (_estado == EstadoAuth.noAutenticado) return;
    unawaited(_cerrarSesionLocal());
    _aviso = 'La sesión expiró. Vuelve a iniciar sesión.';
    notifyListeners();
  }

  Future<void> _cerrarSesionLocal() async {
    await _almacen.limpiar();
    _usuario = null;
    _expira = null;
    _estado = EstadoAuth.noAutenticado;
  }

  void limpiarError() {
    if (_error == null) return;
    _error = null;
    notifyListeners();
  }

  void limpiarAviso() {
    if (_aviso == null) return;
    _aviso = null;
    notifyListeners();
  }
}
