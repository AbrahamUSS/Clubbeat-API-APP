import 'package:clubbeat_app/config/app_config.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('la URL de la API termina en barra', () {
    expect(AppConfig.apiBaseUrl.endsWith('/'), isTrue);
  });

  test('el WebSocket se deriva de la URL de la API', () {
    expect(AppConfig.webSocketUrl.endsWith('/ws'), isTrue);
    expect(
      AppConfig.webSocketUrl.startsWith('ws://') ||
          AppConfig.webSocketUrl.startsWith('wss://'),
      isTrue,
    );
  });
}
