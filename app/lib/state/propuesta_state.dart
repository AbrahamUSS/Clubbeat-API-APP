import 'package:flutter/foundation.dart';

import '../core/api_exception.dart';
import '../models/propuesta_models.dart';
import '../services/propuesta_service.dart';

class PropuestaState extends ChangeNotifier {
  PropuestaState(this._servicio);

  final PropuestaService _servicio;

  int idSesion = 0;
  RankingPropuestas ranking =
      const RankingPropuestas(propuestas: [], misVotos: []);
  List<DecisionHistorial> historial = const [];
  bool cargando = false;
  String? error;

  List<Propuesta> get propuestas => ranking.propuestas;

  bool get hayPropuestas => propuestas.isNotEmpty;

  Future<void> cargar(int id, {bool silencioso = false}) async {
    idSesion = id;
    if (!silencioso) {
      cargando = true;
      error = null;
      notifyListeners();
    }
    try {
      ranking = await _servicio.listar(id);
      error = null;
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
      ranking = await _servicio.listar(idSesion);
      notifyListeners();
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<List<Cancion>> buscar(String texto) {
    return _servicio.buscarCanciones(texto);
  }

  Future<int> crearCancion({
    required String titulo,
    required String artista,
    String version = '',
    String genero = '',
    int? duracionSegundos,
  }) {
    return _servicio.crearCancion(
      titulo: titulo,
      artista: artista,
      version: version,
      genero: genero,
      duracionSegundos: duracionSegundos,
    );
  }

  Future<String?> proponer(int idCancion) async {
    try {
      await _servicio.proponer(idSesion, idCancion);
      await refrescar();
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> votar(int idPropuesta) async {
    try {
      await _servicio.votar(idSesion, idPropuesta);
      await refrescar();
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> decidir(
    int idPropuesta,
    String accion, {
    String? motivo,
  }) async {
    try {
      await _servicio.decidir(idSesion, idPropuesta, accion, motivo: motivo);
      await refrescar();
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }

  Future<String?> cargarHistorial() async {
    try {
      historial = await _servicio.historial(idSesion);
      notifyListeners();
      return null;
    } on ApiException catch (excepcion) {
      return excepcion.mensaje;
    }
  }
}
