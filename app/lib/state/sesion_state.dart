import 'package:flutter/foundation.dart';

import '../core/api_exception.dart';
import '../models/sesion_models.dart';
import '../services/sesion_service.dart';

/// Estado de la sesión que se está viendo (asistente o DJ).
class SesionState extends ChangeNotifier {
  SesionState(this._servicio);

  final SesionService _servicio;

  int idSesion = 0;
  SesionDetalleRespuesta? detalle;
  List<Participante> participantes = const [];
  bool cargando = false;
  String? error;
  String? codigoError;
  bool sinAcceso = false;

  SesionDetalle? get sesion => detalle?.sesion;

  bool get participo => (detalle?.participo ?? false) && !sinAcceso;

  Future<void> cargar(int id, {bool silencioso = false}) async {
    idSesion = id;
    if (!silencioso) {
      cargando = true;
      error = null;
      notifyListeners();
    }
    try {
      detalle = await _servicio.consultar(id);
      error = null;
      codigoError = null;
      sinAcceso = false;
    } on ApiException catch (excepcion) {
      _registrarError(excepcion);
    } finally {
      cargando = false;
      notifyListeners();
    }
  }

  Future<String?> refrescar() async {
    if (idSesion == 0) return null;
    try {
      detalle = await _servicio.consultar(idSesion);
      if (_mostrarParticipantes) {
        participantes = await _servicio.participantes(idSesion);
      }
      error = null;
      codigoError = null;
      sinAcceso = false;
      notifyListeners();
      return null;
    } on ApiException catch (excepcion) {
      _registrarError(excepcion);
      notifyListeners();
      return excepcion.mensaje;
    }
  }

  void _registrarError(ApiException excepcion) {
    error = excepcion.mensaje;
    codigoError = excepcion.codigo;
    sinAcceso = excepcion.codigo == 'sql_52021';
  }

  bool _mostrarParticipantes = false;

  Future<String?> cargarParticipantes() async {
    _mostrarParticipantes = true;
    if (idSesion == 0) return null;
    try {
      participantes = await _servicio.participantes(idSesion);
      notifyListeners();
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> salir() async {
    try {
      await _servicio.salir(idSesion);
      await cargar(idSesion, silencioso: true);
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> bloquear(int idParticipacion) async {
    try {
      await _servicio.bloquear(idSesion, idParticipacion);
      await cargarParticipantes();
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }
}
