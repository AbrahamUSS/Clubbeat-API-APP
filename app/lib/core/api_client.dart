import 'package:dio/dio.dart';

import '../config/app_config.dart';
import '../services/session_storage.dart';
import 'api_exception.dart';

/// Cliente HTTP de ClubBeat.
///
/// Adjunta el JWT a cada petición cuando hay sesión y avisa una sola vez
/// cuando el backend responde 401 para que la app vuelva al login.
class ApiClient {
  ApiClient({required SessionStorage almacen, Dio? dio})
      : _almacen = almacen,
        _dio = dio ?? Dio() {
    _dio.options = BaseOptions(
      baseUrl: AppConfig.apiBaseUrl,
      connectTimeout: const Duration(seconds: 12),
      receiveTimeout: const Duration(seconds: 20),
      sendTimeout: const Duration(seconds: 20),
      headers: const {
        'Accept': 'application/json',
        'Content-Type': 'application/json',
      },
    );
    _dio.interceptors.add(
      InterceptorsWrapper(
        onRequest: (opciones, manejador) {
          final token = _almacen.token;
          if ((token ?? '').isNotEmpty) {
            opciones.headers['Authorization'] = 'Bearer $token';
          }
          manejador.next(opciones);
        },
        onError: (error, manejador) {
          _procesarError(error);
          manejador.next(error);
        },
      ),
    );
  }

  final SessionStorage _almacen;
  final Dio _dio;

  void Function()? onNoAutorizado;
  bool _avisoEnviado = false;

  /// Se llama al iniciar sesión para permitir un nuevo aviso de expiración.
  void reiniciarAviso() => _avisoEnviado = false;

  Future<dynamic> get(String ruta, {Map<String, dynamic>? parametros}) {
    return _ejecutar(() => _dio.get(ruta, queryParameters: parametros));
  }

  Future<dynamic> post(String ruta, {Object? datos}) {
    return _ejecutar(() => _dio.post(ruta, data: datos));
  }

  Future<dynamic> put(String ruta, {Object? datos}) {
    return _ejecutar(() => _dio.put(ruta, data: datos));
  }

  Future<dynamic> delete(String ruta, {Object? datos}) {
    return _ejecutar(() => _dio.delete(ruta, data: datos));
  }

  Future<dynamic> _ejecutar(Future<Response<dynamic>> Function() peticion) async {
    try {
      final respuesta = await peticion();
      return respuesta.data;
    } on DioException catch (error) {
      throw ApiException.desdeDio(error);
    }
  }

  void _procesarError(DioException error) {
    if (error.response?.statusCode != 401) return;
    final ruta = error.requestOptions.path;
    final esLogin = ruta.endsWith('/api/auth/login') || ruta.endsWith('/api/auth/registro');
    if (esLogin || !_almacen.tieneSesion || _avisoEnviado) return;
    _avisoEnviado = true;
    onNoAutorizado?.call();
  }
}
