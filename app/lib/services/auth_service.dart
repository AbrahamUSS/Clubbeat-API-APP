import '../core/api_client.dart';
import '../models/auth_models.dart';

class AuthService {
  AuthService(this._api);

  final ApiClient _api;

  Future<SesionAuth> login(String correo, String contrasena) async {
    final datos = await _api.post(
      '/api/auth/login',
      datos: {'correo': correo.trim().toLowerCase(), 'contrasena': contrasena},
    );
    return SesionAuth.desdeJson(_mapa(datos));
  }

  Future<SesionAuth> registro(
    String nombre,
    String correo,
    String contrasena,
  ) async {
    final datos = await _api.post(
      '/api/auth/registro',
      datos: {
        'nombre': nombre.trim(),
        'correo': correo.trim().toLowerCase(),
        'contrasena': contrasena,
      },
    );
    return SesionAuth.desdeJson(_mapa(datos));
  }

  Future<Perfil> perfil() async {
    final datos = await _api.get('/api/auth/yo');
    return Perfil.desdeJson(_mapa(datos));
  }

  static Map<String, dynamic> _mapa(Object? valor) {
    if (valor is Map<String, dynamic>) return valor;
    if (valor is Map) return valor.cast<String, dynamic>();
    return const {};
  }
}
