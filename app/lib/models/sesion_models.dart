/// Modelos de sesiones y participación.
library;

import '../core/json_utils.dart';

class SesionDetalle {
  const SesionDetalle({
    required this.idSesion,
    required this.nombre,
    required this.estado,
    required this.idDiscoteca,
    required this.discoteca,
    required this.idSala,
    required this.sala,
    required this.inicioProgramado,
    required this.fechaInicioReal,
    required this.fechaFinReal,
    required this.expiracionCodigo,
    required this.dj,
    required this.participantesActivos,
    required this.propuestasAbiertas,
    required this.enCola,
  });

  final int idSesion;
  final String nombre;
  final String estado;
  final int idDiscoteca;
  final String discoteca;
  final int idSala;
  final String sala;
  final DateTime? inicioProgramado;
  final DateTime? fechaInicioReal;
  final DateTime? fechaFinReal;
  final DateTime? expiracionCodigo;
  final String dj;
  final int participantesActivos;
  final int propuestasAbiertas;
  final int enCola;

  bool get activa => estado == 'ACTIVA';

  bool get pausada => estado == 'PAUSADA';

  bool get abierta => activa || pausada;

  bool get finalizada => estado == 'FINALIZADA';

  bool get codigoVigente =>
      expiracionCodigo != null && expiracionCodigo!.isAfter(DateTime.now());

  factory SesionDetalle.desdeJson(Map<String, dynamic> json) {
    return SesionDetalle(
      idSesion: aEntero(json['idSesion']),
      nombre: aCadena(json['nombre']),
      estado: aCadena(json['estado']),
      idDiscoteca: aEntero(json['idDiscoteca']),
      discoteca: aCadena(json['discoteca']),
      idSala: aEntero(json['idSala']),
      sala: aCadena(json['sala']),
      inicioProgramado: aFecha(json['inicioProgramado']),
      fechaInicioReal: aFecha(json['fechaInicioReal']),
      fechaFinReal: aFecha(json['fechaFinReal']),
      expiracionCodigo: aFecha(json['expiracionCodigo']),
      dj: aCadena(json['dj']),
      participantesActivos: aEntero(json['participantesActivos']),
      propuestasAbiertas: aEntero(json['propuestasAbiertas']),
      enCola: aEntero(json['enCola']),
    );
  }
}

class MiParticipacion {
  const MiParticipacion({
    required this.idParticipacion,
    required this.estado,
    required this.fechaIngreso,
    required this.fechaSalida,
  });

  final int idParticipacion;
  final String estado;
  final DateTime? fechaIngreso;
  final DateTime? fechaSalida;

  bool get activa => estado == 'ACTIVA';

  factory MiParticipacion.desdeJson(Map<String, dynamic> json) {
    return MiParticipacion(
      idParticipacion: aEntero(json['idParticipacion']),
      estado: aCadena(json['estado']),
      fechaIngreso: aFecha(json['fechaIngreso']),
      fechaSalida: aFecha(json['fechaSalida']),
    );
  }
}

class SesionDetalleRespuesta {
  const SesionDetalleRespuesta({
    required this.sesion,
    required this.miParticipacion,
  });

  final SesionDetalle sesion;
  final MiParticipacion? miParticipacion;

  bool get participo => miParticipacion?.activa ?? false;

  factory SesionDetalleRespuesta.desdeJson(Map<String, dynamic> json) {
    final participacion = json['miParticipacion'];
    return SesionDetalleRespuesta(
      sesion: SesionDetalle.desdeJson(aMapa(json['sesion'])),
      miParticipacion: participacion == null
          ? null
          : MiParticipacion.desdeJson(aMapa(participacion)),
    );
  }
}

class IngresoResultado {
  const IngresoResultado({
    required this.idSesion,
    required this.nombreSesion,
    required this.idParticipacion,
    required this.esReingreso,
  });

  final int idSesion;
  final String nombreSesion;
  final int idParticipacion;
  final bool esReingreso;

  factory IngresoResultado.desdeJson(Map<String, dynamic> json) {
    return IngresoResultado(
      idSesion: aEntero(json['idSesion']),
      nombreSesion: aCadena(json['nombreSesion']),
      idParticipacion: aEntero(json['idParticipacion']),
      esReingreso: aBooleano(json['esReingreso']),
    );
  }
}

class CodigoAcceso {
  const CodigoAcceso({required this.codigo, required this.expira});

  final String codigo;
  final DateTime? expira;

  factory CodigoAcceso.desdeJson(Map<String, dynamic> json) {
    return CodigoAcceso(
      codigo: aCadena(json['codigo']),
      expira: aFecha(json['expira']),
    );
  }
}

class Participante {
  const Participante({
    required this.idParticipacion,
    required this.idUsuario,
    required this.nombre,
    required this.estado,
    required this.fechaIngreso,
    required this.fechaSalida,
  });

  final int idParticipacion;
  final int idUsuario;
  final String nombre;
  final String estado;
  final DateTime? fechaIngreso;
  final DateTime? fechaSalida;

  bool get activo => estado == 'ACTIVA';

  factory Participante.desdeJson(Map<String, dynamic> json) {
    return Participante(
      idParticipacion: aEntero(json['idParticipacion']),
      idUsuario: aEntero(json['idUsuario']),
      nombre: aCadena(json['nombre']),
      estado: aCadena(json['estado']),
      fechaIngreso: aFecha(json['fechaIngreso']),
      fechaSalida: aFecha(json['fechaSalida']),
    );
  }
}
