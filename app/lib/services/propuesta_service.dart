import '../core/api_client.dart';
import '../core/json_utils.dart';
import '../models/propuesta_models.dart';

class PropuestaService {
  PropuestaService(this._api);

  final ApiClient _api;

  Future<List<Cancion>> buscarCanciones(String texto, {int limite = 20}) async {
    final datos = await _api.get(
      '/api/canciones',
      parametros: {'texto': texto, 'limite': limite},
    );
    if (datos is! List) return const [];
    return aListaMapas(datos).map(Cancion.desdeJson).toList(growable: false);
  }

  Future<int> crearCancion({
    required String titulo,
    required String artista,
    String version = '',
    String genero = '',
    int? duracionSegundos,
  }) async {
    final datos = await _api.post(
      '/api/canciones',
      datos: {
        'titulo': titulo,
        'artista': artista,
        if (version.trim().isNotEmpty) 'version': version.trim(),
        if (genero.trim().isNotEmpty) 'genero': genero.trim(),
        'duracionSegundos': ?duracionSegundos,
      },
    );
    return aEntero(aMapa(datos)['idCancion']);
  }

  Future<RankingPropuestas> listar(int idSesion) async {
    final datos = await _api.get('/api/sesiones/$idSesion/propuestas');
    return RankingPropuestas.desdeJson(aMapa(datos));
  }

  Future<int> proponer(int idSesion, int idCancion) async {
    final datos = await _api.post(
      '/api/sesiones/$idSesion/propuestas',
      datos: {'idCancion': idCancion},
    );
    return aEntero(aMapa(datos)['idPropuesta']);
  }

  Future<void> votar(int idSesion, int idPropuesta) =>
      _api.post('/api/sesiones/$idSesion/propuestas/$idPropuesta/votos');

  Future<void> decidir(
    int idSesion,
    int idPropuesta,
    String accion, {
    String? motivo,
  }) async {
    await _api.post(
      '/api/sesiones/$idSesion/propuestas/$idPropuesta/decision',
      datos: {
        'accion': accion,
        if ((motivo ?? '').trim().isNotEmpty) 'motivo': motivo!.trim(),
      },
    );
  }

  Future<List<DecisionHistorial>> historial(int idSesion) async {
    final datos = await _api.get('/api/sesiones/$idSesion/decisiones');
    if (datos is! List) return const [];
    return aListaMapas(datos)
        .map(DecisionHistorial.desdeJson)
        .toList(growable: false);
  }
}
