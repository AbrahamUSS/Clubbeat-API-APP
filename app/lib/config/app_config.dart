/// Configuración de la app.
///
/// Por defecto apunta a la API desplegada en Render. Para usar una API local,
/// se puede sobreescribir sin cambiar código:
///
/// ```powershell
/// flutter run --dart-define=API_BASE_URL=http://localhost:8080/
/// ```
class AppConfig {
  AppConfig._();

  static const String _urlDefinida = String.fromEnvironment('API_BASE_URL');
  static const String _urlRender = 'https://clubbeat-api.onrender.com/';

  /// URL base de la API con barra final.
  static String get apiBaseUrl {
    if (_urlDefinida.trim().isNotEmpty) {
      return _conBarraFinal(_urlDefinida.trim());
    }
    return _urlRender;
  }

  /// URL del canal STOMP (`/ws`) derivada de [apiBaseUrl].
  static String get webSocketUrl {
    final base = apiBaseUrl;
    final ws = base.startsWith('https://')
        ? base.replaceFirst('https://', 'wss://')
        : base.replaceFirst('http://', 'ws://');
    return '${ws}ws';
  }

  static String _conBarraFinal(String url) =>
      url.endsWith('/') ? url : '$url/';
}
