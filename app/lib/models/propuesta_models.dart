/// Modelos de canciones, propuestas, votos y decisiones.
library;

import '../core/json_utils.dart';

class Cancion {
  const Cancion({
    required this.idCancion,
    required this.titulo,
    required this.artista,
    required this.version,
    required this.genero,
    required this.duracionSegundos,
  });

  final int idCancion;
  final String titulo;
  final String artista;
  final String version;
  final String genero;
  final int? duracionSegundos;

  String get etiqueta => version.isEmpty ? '$titulo — $artista' : '$titulo ($version) — $artista';

  factory Cancion.desdeJson(Map<String, dynamic> json) {
    return Cancion(
      idCancion: aEntero(json['idCancion']),
      titulo: aCadena(json['titulo']),
      artista: aCadena(json['artista']),
      version: aCadena(json['version']),
      genero: aCadena(json['genero']),
      duracionSegundos: aEnteroNulo(json['duracionSegundos']),
    );
  }
}

class Propuesta {
  const Propuesta({
    required this.idPropuesta,
    required this.idCancion,
    required this.titulo,
    required this.artista,
    required this.estado,
    required this.estadoVotacion,
    required this.totalVotos,
    required this.fechaPropuesta,
    required this.puesto,
    required this.empate,
  });

  final int idPropuesta;
  final int idCancion;
  final String titulo;
  final String artista;
  final String estado;
  final String estadoVotacion;
  final int totalVotos;
  final DateTime? fechaPropuesta;
  final int puesto;
  final bool empate;

  bool get aprobada => estado == 'APROBADA';

  bool get pendiente => estado == 'PENDIENTE';

  bool get pospuesta => estado == 'POSPUESTA';

  bool get rechazada => estado == 'RECHAZADA';

  bool get enCola => estado == 'EN_COLA';

  bool get sonando => estado == 'REPRODUCIENDOSE';

  bool get votacionAbierta => estadoVotacion == 'ABIERTA';

  bool get puedeVotarse => aprobada && votacionAbierta;

  String get etiquetaEstado => switch (estado) {
        'PENDIENTE' => 'Pendiente',
        'APROBADA' => 'Aprobada',
        'POSPUESTA' => 'Pospuesta',
        'RECHAZADA' => 'Rechazada',
        'EN_COLA' => 'En cola',
        'REPRODUCIENDOSE' => 'Sonando',
        'REPRODUCIDA' => 'Reproducida',
        'OMITIDA' => 'Omitida',
        'RETIRADA' => 'Retirada',
        _ => estado,
      };

  factory Propuesta.desdeJson(Map<String, dynamic> json) {
    return Propuesta(
      idPropuesta: aEntero(json['idPropuesta']),
      idCancion: aEntero(json['idCancion']),
      titulo: aCadena(json['titulo']),
      artista: aCadena(json['artista']),
      estado: aCadena(json['estado']),
      estadoVotacion: aCadena(json['estadoVotacion']),
      totalVotos: aEntero(json['totalVotos']),
      fechaPropuesta: aFecha(json['fechaPropuesta']),
      puesto: aEntero(json['puesto']),
      empate: aBooleano(json['empate']),
    );
  }
}

class RankingPropuestas {
  const RankingPropuestas({required this.propuestas, required this.misVotos});

  final List<Propuesta> propuestas;
  final List<int> misVotos;

  factory RankingPropuestas.desdeJson(Map<String, dynamic> json) {
    final votos = json['misVotos'];
    return RankingPropuestas(
      propuestas: aListaMapas(json['propuestas'])
          .map(Propuesta.desdeJson)
          .toList(growable: false),
      misVotos: votos is List
          ? votos.map(aEntero).toList(growable: false)
          : const [],
    );
  }
}

class DecisionHistorial {
  const DecisionHistorial({
    required this.idDecision,
    required this.idPropuesta,
    required this.titulo,
    required this.artista,
    required this.accion,
    required this.estadoAnterior,
    required this.estadoNuevo,
    required this.motivo,
    required this.fechaDecision,
    required this.dj,
  });

  final int idDecision;
  final int idPropuesta;
  final String titulo;
  final String artista;
  final String accion;
  final String estadoAnterior;
  final String estadoNuevo;
  final String motivo;
  final DateTime? fechaDecision;
  final String dj;

  factory DecisionHistorial.desdeJson(Map<String, dynamic> json) {
    return DecisionHistorial(
      idDecision: aEntero(json['idDecision']),
      idPropuesta: aEntero(json['idPropuesta']),
      titulo: aCadena(json['titulo']),
      artista: aCadena(json['artista']),
      accion: aCadena(json['accion']),
      estadoAnterior: aCadena(json['estadoAnterior']),
      estadoNuevo: aCadena(json['estadoNuevo']),
      motivo: aCadena(json['motivo']),
      fechaDecision: aFecha(json['fechaDecision']),
      dj: aCadena(json['dj']),
    );
  }
}
