/// Modelos de la ronda de desempate y de los eventos en vivo.
library;

import '../core/json_utils.dart';

class RondaDesempate {
  const RondaDesempate({
    required this.idRonda,
    required this.estado,
    required this.fechaApertura,
    required this.fechaCierre,
    required this.fechaCierrePrevista,
    required this.segundosRestantes,
  });

  final int idRonda;
  final String estado;
  final DateTime? fechaApertura;
  final DateTime? fechaCierre;
  final DateTime? fechaCierrePrevista;
  final int segundosRestantes;

  bool get abierta => estado == 'ABIERTA';

  bool get cerrada => estado == 'CERRADA';

  factory RondaDesempate.desdeJson(Map<String, dynamic> json) {
    return RondaDesempate(
      idRonda: aEntero(json['idRonda']),
      estado: aCadena(json['estado']),
      fechaApertura: aFecha(json['fechaApertura']),
      fechaCierre: aFecha(json['fechaCierre']),
      fechaCierrePrevista: aFecha(json['fechaCierrePrevista']),
      segundosRestantes: aEntero(json['segundosRestantes']),
    );
  }
}

class CandidataDesempate {
  const CandidataDesempate({
    required this.idPropuesta,
    required this.titulo,
    required this.artista,
    required this.votos,
    required this.miVoto,
    required this.ganadora,
  });

  final int idPropuesta;
  final String titulo;
  final String artista;
  final int votos;
  final bool miVoto;
  final bool ganadora;

  factory CandidataDesempate.desdeJson(Map<String, dynamic> json) {
    return CandidataDesempate(
      idPropuesta: aEntero(json['idPropuesta']),
      titulo: aCadena(json['titulo']),
      artista: aCadena(json['artista']),
      votos: aEntero(json['votos'] ?? json['totalVotos']),
      miVoto: aBooleano(json['miVoto']),
      ganadora: aBooleano(json['ganadora']),
    );
  }
}

class DesempateConsultado {
  const DesempateConsultado({required this.ronda, required this.candidatas});

  final RondaDesempate? ronda;
  final List<CandidataDesempate> candidatas;

  factory DesempateConsultado.desdeJson(Map<String, dynamic> json) {
    final ronda = json['ronda'];
    return DesempateConsultado(
      ronda: ronda == null ? null : RondaDesempate.desdeJson(aMapa(ronda)),
      candidatas: aListaMapas(json['candidatas'])
          .map(CandidataDesempate.desdeJson)
          .toList(growable: false),
    );
  }
}

class DesempateAbierto {
  const DesempateAbierto({
    required this.idRonda,
    required this.fechaCierrePrevista,
    required this.candidatas,
  });

  final int idRonda;
  final DateTime? fechaCierrePrevista;
  final List<CandidataDesempate> candidatas;

  factory DesempateAbierto.desdeJson(Map<String, dynamic> json) {
    return DesempateAbierto(
      idRonda: aEntero(json['idRonda']),
      fechaCierrePrevista: aFecha(json['fechaCierrePrevista']),
      candidatas: aListaMapas(json['candidatas'])
          .map(CandidataDesempate.desdeJson)
          .toList(growable: false),
    );
  }
}

class DesempateResultado {
  const DesempateResultado({
    required this.idSesion,
    required this.idRonda,
    required this.idPropuesta,
    required this.titulo,
    required this.artista,
    required this.votos,
    required this.ganadora,
  });

  final int idSesion;
  final int idRonda;
  final int idPropuesta;
  final String titulo;
  final String artista;
  final int votos;
  final bool ganadora;

  factory DesempateResultado.desdeJson(Map<String, dynamic> json) {
    return DesempateResultado(
      idSesion: aEntero(json['idSesion']),
      idRonda: aEntero(json['idRonda']),
      idPropuesta: aEntero(json['idPropuesta']),
      titulo: aCadena(json['titulo']),
      artista: aCadena(json['artista']),
      votos: aEntero(json['votos']),
      ganadora: aBooleano(json['ganadora']),
    );
  }
}

class EventoSesion {
  const EventoSesion({
    required this.tipo,
    required this.idSesion,
    required this.fecha,
    required this.datos,
  });

  final String tipo;
  final int idSesion;
  final DateTime? fecha;
  final Map<String, dynamic> datos;

  factory EventoSesion.desdeJson(Map<String, dynamic> json) {
    return EventoSesion(
      tipo: aCadena(json['tipo']),
      idSesion: aEntero(json['idSesion']),
      fecha: aFecha(json['fecha']),
      datos: aMapa(json['datos']),
    );
  }
}
