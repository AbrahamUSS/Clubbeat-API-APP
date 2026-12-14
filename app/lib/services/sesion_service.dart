import '../core/api_client.dart';
import '../core/json_utils.dart';
import '../models/sesion_models.dart';

class SesionService {
  SesionService(this._api);

  final ApiClient _api;

  Future<int> crear(int idSala, String nombre, {DateTime? inicioProgramado}) async {
    final datos = await _api.post(
      '/api/sesiones',
      datos: {
        'idSala': idSala,
        'nombre': nombre,
        'inicioProgramado': inicioProgramado?.toUtc().toIso8601String(),
      },
    );
    return aEntero(aMapa(datos)['idSesion']);
  }

  Future<SesionDetalleRespuesta> consultar(int idSesion) async {
    final datos = await _api.get('/api/sesiones/$idSesion');
    return SesionDetalleRespuesta.desdeJson(aMapa(datos));
  }

  Future<CodigoAcceso> abrir(int idSesion) async {
    final datos = await _api.post('/api/sesiones/$idSesion/abrir');
    return CodigoAcceso.desdeJson(aMapa(datos));
  }

  Future<CodigoAcceso> regenerarCodigo(int idSesion) async {
    final datos = await _api.post('/api/sesiones/$idSesion/codigo');
    return CodigoAcceso.desdeJson(aMapa(datos));
  }

  Future<void> pausar(int idSesion) => _api.post('/api/sesiones/$idSesion/pausar');

  Future<void> reanudar(int idSesion) => _api.post('/api/sesiones/$idSesion/reanudar');

  Future<void> cerrar(int idSesion) => _api.post('/api/sesiones/$idSesion/cerrar');

  Future<void> cancelar(int idSesion) => _api.post('/api/sesiones/$idSesion/cancelar');

  Future<void> liberar(int idSesion) => _api.post('/api/sesiones/$idSesion/liberar');

  Future<IngresoResultado> ingresar(String codigo) async {
    final datos = await _api.post(
      '/api/sesiones/ingresar',
      datos: {'codigo': codigo},
    );
    return IngresoResultado.desdeJson(aMapa(datos));
  }

  Future<void> salir(int idSesion) =>
      _api.delete('/api/sesiones/$idSesion/participacion');

  Future<List<Participante>> participantes(int idSesion) async {
    final datos = await _api.get('/api/sesiones/$idSesion/participantes');
    if (datos is! List) return const [];
    return aListaMapas(datos)
        .map(Participante.desdeJson)
        .toList(growable: false);
  }

  Future<void> bloquear(int idSesion, int idParticipacion) =>
      _api.post('/api/sesiones/$idSesion/participantes/$idParticipacion/bloquear');
}
