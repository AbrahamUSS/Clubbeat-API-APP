import 'package:flutter/foundation.dart';

/// Configuración de la app. La URL de la API se puede cambiar sin recompilar
/// el código fuente:
///
/// ```powershell
/// flutter run --dart-define=API_BASE_URL=http://192.168.1.50:8080/
/// ```
class AppConfig {
  AppConfig._();

  static const String _urlDefinida = String.fromEnvironment('API_BASE_URL');

  /// URL base de la API con barra final.
  static String get apiBaseUrl {
    if (_urlDefinida.trim().isNotEmpty) {
      return _conBarraFinal(_urlDefinida.trim());
    }
    if (kIsWeb) {
      return 'http://localhost:8080/';
    }
    if (defaultTargetPlatform == TargetPlatform.android) {
      // 10.0.2.2 es el host visto desde el emulador Android.
      return 'http://10.0.2.2:8080/';
    }
    return 'http://localhost:8080/';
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
