import 'package:dio/dio.dart';

/// Error de API con el formato `ProblemDetails` del backend ClubBeat.
///
/// El backend responde `application/problem+json` con los campos
/// `type`, `title`, `status`, `detail` y `codigo`.
class ApiException implements Exception {
  const ApiException({
    required this.mensaje,
    this.status,
    this.codigo = '',
    this.titulo = '',
    this.detalle,
  });

  final int? status;
  final String codigo;
  final String titulo;
  final String mensaje;
  final String? detalle;

  bool get esNoAutorizado => status == 401;

  bool get esSinConexion => status == null;

  bool get esConflicto => status == 409;

  factory ApiException.desdeDio(DioException error) {
    final respuesta = error.response;
    final datos = respuesta?.data;

    if (datos is Map) {
      final detalle = _texto(datos['detail']);
      final titulo = _texto(datos['title']);
      final codigo = _texto(datos['codigo']);
      final mensaje = detalle.isNotEmpty
          ? detalle
          : _mensajeConocido(codigo).isNotEmpty
              ? _mensajeConocido(codigo)
              : titulo.isNotEmpty
                  ? titulo
                  : _mensajePorEstado(respuesta?.statusCode);
      return ApiException(
        status: respuesta?.statusCode,
        codigo: codigo,
        titulo: titulo,
        mensaje: mensaje,
        detalle: detalle.isEmpty ? null : detalle,
      );
    }

    if (respuesta != null) {
      return ApiException(
        status: respuesta.statusCode,
        mensaje: _mensajePorEstado(respuesta.statusCode),
      );
    }

    final mensaje = switch (error.type) {
      DioExceptionType.connectionTimeout ||
      DioExceptionType.receiveTimeout ||
      DioExceptionType.sendTimeout =>
        'La conexión tardó demasiado. Revisa tu red e inténtalo de nuevo.',
      DioExceptionType.connectionError =>
        'No se pudo conectar con el servidor. Verifica que la API esté encendida.',
      _ => 'Ocurrió un error inesperado. Inténtalo de nuevo.',
    };
    return ApiException(mensaje: mensaje);
  }

  static String _texto(Object? valor) => valor is String ? valor.trim() : '';

  static String _mensajePorEstado(int? status) {
    return switch (status) {
      400 => 'La solicitud no es válida.',
      401 => 'La sesión expiró o las credenciales no son correctas.',
      403 => 'No tienes permiso para realizar esta acción.',
      404 => 'El recurso solicitado no existe.',
      409 => 'La operación entra en conflicto con el estado actual.',
      final int s when s >= 500 =>
        'El servidor tuvo un problema. Inténtalo más tarde.',
      _ => 'Ocurrió un error inesperado. Inténtalo de nuevo.',
    };
  }

  static String _mensajeConocido(String codigo) {
    return switch (codigo) {
      'correo_duplicado' => 'Ese correo ya tiene una cuenta.',
      'correo_invalido' => 'El correo no es válido.',
      'contrasena_corta' => 'La contraseña es demasiado corta.',
      'contrasena_larga' => 'La contraseña es demasiado larga.',
      'contrasena_debil' =>
        'La contraseña debe incluir al menos una letra y un número.',
      'nombre_invalido' => 'El nombre es obligatorio y no puede superar 120 caracteres.',
      'sql_52026' => 'La sala ya tiene una sesión activa.',
      'sql_52023' => 'El código de acceso no es válido o ya venció.',
      'sql_52024' || 'sql_52100' => 'La sesión no está activa.',
      'sql_52107' => 'Ya hay una ronda de desempate abierta.',
      'sql_52108' => 'La ronda de desempate ya no está abierta.',
      'sql_52109' => 'Ya votaste en esta ronda.',
      'sql_51006' => 'La votación está congelada por el desempate.',
      'sql_51007' => 'Ya votaste por esta propuesta.',
      _ => '',
    };
  }

  @override
  String toString() => mensaje;

  Map<String, dynamic> toJson() => {
        'status': status,
        'codigo': codigo,
        'titulo': titulo,
        'mensaje': mensaje,
        'detalle': detalle,
      };
}
