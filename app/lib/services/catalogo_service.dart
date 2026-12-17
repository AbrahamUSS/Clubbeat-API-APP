import '../core/api_client.dart';
import '../core/json_utils.dart';
import '../models/catalogo_models.dart';

class CatalogoService {
  CatalogoService(this._api);

  final ApiClient _api;

  Future<List<Discoteca>> discotecas() async {
    final datos = await _api.get('/api/discotecas');
    return _lista(datos).map(Discoteca.desdeJson).toList(growable: false);
  }

  Future<List<Sala>> salas(int idDiscoteca) async {
    final datos = await _api.get('/api/discotecas/$idDiscoteca/salas');
    return _lista(datos).map(Sala.desdeJson).toList(growable: false);
  }

  Future<List<Sala>> salasDelDj() async {
    final datos = await _api.get('/api/dj/salas');
    return _lista(datos).map(Sala.desdeJson).toList(growable: false);
  }

  Future<Sala> crearSala(
    int idDiscoteca,
    String nombre,
    String descripcion,
  ) async {
    final datos = await _api.post(
      '/api/discotecas/$idDiscoteca/salas',
      datos: {'nombre': nombre, 'descripcion': descripcion},
    );
    return Sala.desdeJson(aMapa(datos));
  }

  Future<List<SesionResumen>> sesiones(int idDiscoteca) async {
    final datos = await _api.get('/api/discotecas/$idDiscoteca/sesiones');
    return _lista(datos).map(SesionResumen.desdeJson).toList(growable: false);
  }

  Future<int> asignarMiembro(
    int idDiscoteca,
    String correo,
    String rol,
    List<int> idsSalas,
  ) async {
    final datos = await _api.post(
      '/api/discotecas/$idDiscoteca/miembros',
      datos: {'correo': correo, 'rol': rol, 'idsSalas': idsSalas},
    );
    return aEntero(aMapa(datos)['idMembresia']);
  }

  Future<List<DjSala>> djSalas(int idDiscoteca) async {
    final datos = await _api.get('/api/discotecas/$idDiscoteca/dj-salas');
    return _lista(datos).map(DjSala.desdeJson).toList(growable: false);
  }

  Future<void> asignarDjSala(
    int idDiscoteca,
    int idSala,
    String correo,
  ) async {
    await _api.post(
      '/api/discotecas/$idDiscoteca/salas/$idSala/dj',
      datos: {'correo': correo},
    );
  }

  Future<void> desasignarDjSala(int idDiscoteca, int idSala) async {
    await _api.delete('/api/discotecas/$idDiscoteca/salas/$idSala/dj');
  }

  Future<void> eliminarSala(int idDiscoteca, int idSala) async {
    await _api.delete('/api/discotecas/$idDiscoteca/salas/$idSala');
  }

  static List<Map<String, dynamic>> _lista(Object? datos) {
    if (datos is List) return aListaMapas(datos);
    return const [];
  }
}
