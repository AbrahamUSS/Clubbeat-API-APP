import '../core/api_client.dart';
import '../core/json_utils.dart';
import '../models/desempate_models.dart';

class DesempateService {
  DesempateService(this._api);

  final ApiClient _api;

  Future<DesempateAbierto> abrir(int idSesion, {List<int>? idPropuestas}) async {
    final datos = await _api.post(
      '/api/sesiones/$idSesion/desempate',
      datos: idPropuestas == null || idPropuestas.isEmpty
          ? null
          : {'idPropuestas': idPropuestas},
    );
    return DesempateAbierto.desdeJson(aMapa(datos));
  }

  Future<DesempateConsultado> consultar(int idSesion) async {
    final datos = await _api.get('/api/sesiones/$idSesion/desempate');
    return DesempateConsultado.desdeJson(aMapa(datos));
  }

  Future<void> votar(int idSesion, int idRonda, int idPropuesta) =>
      _api.post(
        '/api/sesiones/$idSesion/desempate/$idRonda/votos',
        datos: {'idPropuesta': idPropuesta},
      );

  Future<List<DesempateResultado>> cerrar(int idSesion, int idRonda) async {
    final datos = await _api.post('/api/sesiones/$idSesion/desempate/$idRonda/cerrar');
    if (datos is! List) return const [];
    return aListaMapas(datos)
        .map(DesempateResultado.desdeJson)
        .toList(growable: false);
  }
}
