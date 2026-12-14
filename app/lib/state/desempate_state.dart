import 'dart:async';

import 'package:flutter/foundation.dart';

import '../core/api_exception.dart';
import '../models/desempate_models.dart';
import '../services/desempate_service.dart';

class DesempateState extends ChangeNotifier {
  DesempateState(this._servicio);

  final DesempateService _servicio;

  int idSesion = 0;
  DesempateConsultado? consulta;
  bool cargando = false;
  String? error;
  int segundos = 0;

  Timer? _ticker;
  DateTime? _ultimaActualizacion;
  bool _escuchandoVencimiento = false;

  RondaDesempate? get ronda => consulta?.ronda;

  List<CandidataDesempate> get candidatas => consulta?.candidatas ?? const [];

  bool get hayRonda => ronda != null;

  bool get abierta => ronda?.abierta ?? false;

  bool get cerrada => ronda?.cerrada ?? false;

  CandidataDesempate? get ganadora {
    for (final candidata in candidatas) {
      if (candidata.ganadora) return candidata;
    }
    return null;
  }

  Future<void> cargar(int id, {bool silencioso = false}) async {
    idSesion = id;
    if (!silencioso) {
      cargando = true;
      error = null;
      notifyListeners();
    }
    try {
      consulta = await _servicio.consultar(id);
      error = null;
      _actualizarContador();
      _iniciarTicker();
    } on ApiException catch (excepcion) {
      error = excepcion.mensaje;
    } finally {
      cargando = false;
      notifyListeners();
    }
  }

  Future<String?> refrescar() async {
    if (idSesion == 0) return null;
    try {
      consulta = await _servicio.consultar(idSesion);
      _actualizarContador();
      _iniciarTicker();
      notifyListeners();
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> abrir({List<int>? idPropuestas}) async {
    try {
      await _servicio.abrir(idSesion, idPropuestas: idPropuestas);
      await refrescar();
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> votar(int idPropuesta) async {
    final actual = ronda;
    if (actual == null) return 'No hay una ronda de desempate.';
    try {
      await _servicio.votar(idSesion, actual.idRonda, idPropuesta);
      await refrescar();
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<List<DesempateResultado>?> cerrar() async {
    final actual = ronda;
    if (actual == null) return null;
    try {
      final resultados = await _servicio.cerrar(idSesion, actual.idRonda);
      await refrescar();
      return resultados;
    } on ApiException catch (excepcion) {
      error = excepcion.mensaje;
      notifyListeners();
      return null;
    }
  }

  void _actualizarContador() {
    final actual = ronda;
    if (actual == null) {
      segundos = 0;
      return;
    }
    final prevista = actual.fechaCierrePrevista;
    if (prevista != null) {
      final restantes = prevista.difference(DateTime.now()).inSeconds;
      segundos = restantes < 0 ? 0 : restantes;
    } else {
      segundos = actual.segundosRestantes;
    }
  }

  void _iniciarTicker() {
    _ticker?.cancel();
    if (!abierta) return;
    _ticker = Timer.periodic(const Duration(seconds: 1), (_) {
      if (segundos > 0) {
        segundos--;
        notifyListeners();
      }
      if (segundos <= 0) {
        _pedirCierreVencido();
      }
    });
  }

  Future<void> _pedirCierreVencido() async {
    if (_escuchandoVencimiento) return;
    final ahora = DateTime.now();
    if (_ultimaActualizacion != null &&
        ahora.difference(_ultimaActualizacion!).inSeconds < 3) {
      return;
    }
    _escuchandoVencimiento = true;
    _ultimaActualizacion = ahora;
    try {
      await refrescar();
    } finally {
      _escuchandoVencimiento = false;
    }
  }

  @override
  void dispose() {
    _ticker?.cancel();
    super.dispose();
  }
}
