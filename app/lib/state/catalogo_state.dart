import 'package:flutter/foundation.dart';

import '../core/api_exception.dart';
import '../models/catalogo_models.dart';
import '../services/catalogo_service.dart';
import '../services/sesion_service.dart';

class CatalogoState extends ChangeNotifier {
  CatalogoState(this._catalogo, this._sesiones);

  final CatalogoService _catalogo;
  final SesionService _sesiones;

  List<Discoteca> discotecas = const [];
  List<Sala> salas = const [];
  List<SesionResumen> sesiones = const [];
  List<DjSala> djSalas = const [];
  int? idDiscoteca;
  bool cargando = false;
  String? error;

  Discoteca? get discotecaActual {
    for (final discoteca in discotecas) {
      if (discoteca.idDiscoteca == idDiscoteca) return discoteca;
    }
    return null;
  }

  Future<void> cargarDiscotecas() async {
    cargando = true;
    error = null;
    notifyListeners();
    try {
      discotecas = await _catalogo.discotecas();
    } on ApiException catch (excepcion) {
      error = excepcion.mensaje;
    } finally {
      cargando = false;
      notifyListeners();
    }
  }

  Future<void> cargarDiscoteca(int id, {bool silencioso = false}) async {
    idDiscoteca = id;
    if (!silencioso) {
      cargando = true;
      error = null;
      notifyListeners();
    }
    try {
      final resultados = await Future.wait([
        _catalogo.salas(id),
        _catalogo.sesiones(id),
        _catalogo.djSalas(id),
      ]);
      salas = resultados[0] as List<Sala>;
      sesiones = resultados[1] as List<SesionResumen>;
      djSalas = resultados[2] as List<DjSala>;
      error = null;
    } on ApiException catch (excepcion) {
      error = excepcion.mensaje;
    } finally {
      cargando = false;
      notifyListeners();
    }
  }

  Future<String?> refrescar() async {
    if (idDiscoteca == null) return null;
    try {
      await cargarDiscoteca(idDiscoteca!, silencioso: true);
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> crearSala(String nombre, String descripcion) async {
    if (idDiscoteca == null) return 'No hay una discoteca seleccionada.';
    try {
      await _catalogo.crearSala(idDiscoteca!, nombre, descripcion);
      await cargarDiscoteca(idDiscoteca!, silencioso: true);
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> asignarMiembro(
    String correo,
    String rol,
    List<int> idsSalas,
  ) async {
    if (idDiscoteca == null) return 'No hay una discoteca seleccionada.';
    try {
      await _catalogo.asignarMiembro(idDiscoteca!, correo, rol, idsSalas);
      await cargarDiscoteca(idDiscoteca!, silencioso: true);
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> asignarDj(int idSala, String correo) async {
    if (idDiscoteca == null) return 'No hay una discoteca seleccionada.';
    try {
      await _catalogo.asignarDjSala(idDiscoteca!, idSala, correo);
      await cargarDiscoteca(idDiscoteca!, silencioso: true);
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> desasignarDj(int idSala) async {
    if (idDiscoteca == null) return 'No hay una discoteca seleccionada.';
    try {
      await _catalogo.desasignarDjSala(idDiscoteca!, idSala);
      await cargarDiscoteca(idDiscoteca!, silencioso: true);
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> liberarSesion(int idSesion) async {
    try {
      await _sesiones.liberar(idSesion);
      if (idDiscoteca != null) {
        await cargarDiscoteca(idDiscoteca!, silencioso: true);
      }
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }
}
