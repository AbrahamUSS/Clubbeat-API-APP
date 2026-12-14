import 'package:clubbeat_app/core/api_client.dart';
import 'package:clubbeat_app/core/api_exception.dart';
import 'package:clubbeat_app/models/sesion_models.dart';
import 'package:clubbeat_app/services/sesion_service.dart';
import 'package:clubbeat_app/services/session_storage.dart';
import 'package:clubbeat_app/state/sesion_state.dart';
import 'package:flutter_test/flutter_test.dart';

class _SesionServiceFalso extends SesionService {
  _SesionServiceFalso(this.respuestas)
      : super(ApiClient(almacen: SessionStorage()));

  final List<Object> respuestas;
  int llamadas = 0;

  @override
  Future<SesionDetalleRespuesta> consultar(int idSesion) async {
    final respuesta = respuestas[llamadas.clamp(0, respuestas.length - 1)];
    llamadas++;
    if (respuesta is ApiException) throw respuesta;
    return respuesta as SesionDetalleRespuesta;
  }
}

SesionDetalleRespuesta _detalle({bool participo = true}) {
  return SesionDetalleRespuesta(
    sesion: const SesionDetalle(
      idSesion: 14,
      nombre: 'Sesión de prueba',
      estado: 'ACTIVA',
      idDiscoteca: 1,
      discoteca: 'ClubBeat Demo',
      idSala: 4,
      sala: 'Sala Fase 7',
      inicioProgramado: null,
      fechaInicioReal: null,
      fechaFinReal: null,
      expiracionCodigo: null,
      dj: 'Administrador Demo',
      participantesActivos: 1,
      propuestasAbiertas: 2,
      enCola: 0,
    ),
    miParticipacion: participo
        ? const MiParticipacion(
            idParticipacion: 26,
            estado: 'ACTIVA',
            fechaIngreso: null,
            fechaSalida: null,
          )
        : null,
  );
}

void main() {
  test('un 403 sql_52021 marca la sesión como sin acceso', () async {
    final servicio = _SesionServiceFalso([
      const ApiException(
        status: 403,
        codigo: 'sql_52021',
        mensaje: 'No tiene acceso a esta sesión.',
      ),
    ]);
    final estado = SesionState(servicio);

    await estado.cargar(14);

    expect(estado.sinAcceso, isTrue);
    expect(estado.participo, isFalse);
    expect(estado.codigoError, 'sql_52021');
    expect(estado.error, 'No tiene acceso a esta sesión.');
    expect(estado.sesion, isNull);
    estado.dispose();
  });

  test('un refresco correcto vuelve a habilitar la participación', () async {
    final servicio = _SesionServiceFalso([
      const ApiException(
        status: 403,
        codigo: 'sql_52021',
        mensaje: 'No tiene acceso a esta sesión.',
      ),
      _detalle(),
    ]);
    final estado = SesionState(servicio);

    await estado.cargar(14);
    expect(estado.sinAcceso, isTrue);

    await estado.refrescar();

    expect(estado.sinAcceso, isFalse);
    expect(estado.codigoError, isNull);
    expect(estado.error, isNull);
    expect(estado.participo, isTrue);
    expect(estado.sesion?.idSesion, 14);
    estado.dispose();
  });

  test('una sesión cerrada conserva el detalle pero sin acceso', () async {
    final servicio = _SesionServiceFalso([
      _detalle(),
      const ApiException(
        status: 403,
        codigo: 'sql_52021',
        mensaje: 'No tiene acceso a esta sesión.',
      ),
    ]);
    final estado = SesionState(servicio);

    await estado.cargar(14);
    expect(estado.participo, isTrue);

    await estado.refrescar();

    expect(estado.sinAcceso, isTrue);
    expect(estado.participo, isFalse);
    expect(estado.sesion?.idSesion, 14);
    estado.dispose();
  });
}
