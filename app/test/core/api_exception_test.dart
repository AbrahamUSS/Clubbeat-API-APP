import 'package:clubbeat_app/core/api_exception.dart';
import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';

RequestOptions _opciones() => RequestOptions(path: '/api/auth/login');

DioException _error({
  int? status,
  Object? datos,
  DioExceptionType tipo = DioExceptionType.badResponse,
}) {
  return DioException(
    requestOptions: _opciones(),
    type: tipo,
    response: status == null
        ? null
        : Response<dynamic>(
            requestOptions: _opciones(),
            statusCode: status,
            data: datos,
          ),
  );
}

void main() {
  group('ApiException.desdeDio', () {
    test('lee el ProblemDetails y conserva el código', () {
      final excepcion = ApiException.desdeDio(
        _error(
          status: 409,
          datos: {
            'type': 'https://clubbeat/errores/sql_52026',
            'title': 'Conflicto',
            'status': 409,
            'detail': 'La sala ya tiene una sesión activa.',
            'codigo': 'sql_52026',
          },
        ),
      );

      expect(excepcion.status, 409);
      expect(excepcion.codigo, 'sql_52026');
      expect(excepcion.mensaje, 'La sala ya tiene una sesión activa.');
      expect(excepcion.esConflicto, isTrue);
      expect(excepcion.esNoAutorizado, isFalse);
    });

    test('usa un mensaje conocido cuando no hay detalle', () {
      final excepcion = ApiException.desdeDio(
        _error(status: 401, datos: {'codigo': 'correo_duplicado'}),
      );

      expect(excepcion.esNoAutorizado, isTrue);
      expect(excepcion.mensaje, 'Ese correo ya tiene una cuenta.');
    });

    test('traduce errores de conexión', () {
      final excepcion = ApiException.desdeDio(
        _error(tipo: DioExceptionType.connectionError),
      );

      expect(excepcion.esSinConexion, isTrue);
      expect(excepcion.mensaje, contains('No se pudo conectar'));
    });

    test('traduce un 401 sin cuerpo', () {
      final excepcion = ApiException.desdeDio(_error(status: 401));
      expect(excepcion.esNoAutorizado, isTrue);
      expect(excepcion.mensaje, contains('sesión'));
    });
  });
}
