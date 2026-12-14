/// Modelos de catálogo: discotecas, salas, sesiones resumidas y DJ por sala.
library;

import '../core/json_utils.dart';

class Discoteca {
  const Discoteca({
    required this.idDiscoteca,
    required this.nombre,
    required this.direccion,
    required this.miRol,
  });

  final int idDiscoteca;
  final String nombre;
  final String direccion;
  final String miRol;

  bool get puedoAdministrar =>
      miRol == 'ADMIN_DISCOTECA' ||
      miRol == 'ADMIN' ||
      miRol == 'ADMINISTRADOR';

  factory Discoteca.desdeJson(Map<String, dynamic> json) {
    return Discoteca(
      idDiscoteca: aEntero(json['idDiscoteca']),
      nombre: aCadena(json['nombre']),
      direccion: aCadena(json['direccion']),
      miRol: aCadena(json['miRol']),
    );
  }
}

class Sala {
  const Sala({
    required this.idSala,
    required this.idDiscoteca,
    required this.nombre,
    required this.descripcion,
    required this.activa,
    required this.sesionesEnCurso,
  });

  final int idSala;
  final int idDiscoteca;
  final String nombre;
  final String descripcion;
  final bool activa;
  final int sesionesEnCurso;

  bool get ocupada => sesionesEnCurso > 0;

  factory Sala.desdeJson(Map<String, dynamic> json) {
    return Sala(
      idSala: aEntero(json['idSala']),
      idDiscoteca: aEntero(json['idDiscoteca']),
      nombre: aCadena(json['nombre']),
      descripcion: aCadena(json['descripcion']),
      activa: aBooleano(json['activa']),
      sesionesEnCurso: aEntero(json['sesionesEnCurso']),
    );
  }
}

class SesionResumen {
  const SesionResumen({
    required this.idSesion,
    required this.nombre,
    required this.estado,
    required this.idSala,
    required this.sala,
    required this.inicioProgramado,
    required this.fechaInicioReal,
    required this.fechaFinReal,
    required this.codigoVigente,
  });

  final int idSesion;
  final String nombre;
  final String estado;
  final int idSala;
  final String sala;
  final DateTime? inicioProgramado;
  final DateTime? fechaInicioReal;
  final DateTime? fechaFinReal;
  final bool codigoVigente;

  bool get abierta => estado == 'ACTIVA' || estado == 'PAUSADA';

  bool get puedeLiberarse =>
      estado == 'PROGRAMADA' || estado == 'ACTIVA' || estado == 'PAUSADA';

  factory SesionResumen.desdeJson(Map<String, dynamic> json) {
    return SesionResumen(
      idSesion: aEntero(json['idSesion']),
      nombre: aCadena(json['nombre']),
      estado: aCadena(json['estado']),
      idSala: aEntero(json['idSala']),
      sala: aCadena(json['sala']),
      inicioProgramado: aFecha(json['inicioProgramado']),
      fechaInicioReal: aFecha(json['fechaInicioReal']),
      fechaFinReal: aFecha(json['fechaFinReal']),
      codigoVigente: aBooleano(json['codigoVigente']),
    );
  }
}

class DjSala {
  const DjSala({
    required this.idSala,
    required this.nombreSala,
    required this.salaActiva,
    required this.idMembresiaDj,
    required this.idUsuarioDj,
    required this.nombreDj,
    required this.correoDj,
  });

  final int idSala;
  final String nombreSala;
  final bool salaActiva;
  final int? idMembresiaDj;
  final int? idUsuarioDj;
  final String? nombreDj;
  final String? correoDj;

  bool get asignada => idUsuarioDj != null;

  factory DjSala.desdeJson(Map<String, dynamic> json) {
    return DjSala(
      idSala: aEntero(json['idSala']),
      nombreSala: aCadena(json['nombreSala']),
      salaActiva: aBooleano(json['salaActiva']),
      idMembresiaDj: aEnteroNulo(json['idMembresiaDJ']),
      idUsuarioDj: aEnteroNulo(json['idUsuarioDJ']),
      nombreDj: aCadenaNula(json['nombreDJ']),
      correoDj: aCadenaNula(json['correoDJ']),
    );
  }
}
