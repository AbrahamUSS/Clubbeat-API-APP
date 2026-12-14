/// Modelos de autenticación y perfil.
library;

import '../core/json_utils.dart';

class Membresia {
  const Membresia({
    required this.idMembresia,
    required this.idDiscoteca,
    required this.discoteca,
    required this.rol,
  });

  final int idMembresia;
  final int idDiscoteca;
  final String discoteca;
  final String rol;

  bool get esDj => rol == 'DJ';

  bool get esAdministrador =>
      rol == 'ADMIN_DISCOTECA' || rol == 'ADMIN' || rol == 'ADMINISTRADOR';

  bool get puedePanelDj => esDj || esAdministrador;

  factory Membresia.desdeJson(Map<String, dynamic> json) {
    return Membresia(
      idMembresia: aEntero(json['idMembresia']),
      idDiscoteca: aEntero(json['idDiscoteca']),
      discoteca: aCadena(json['discoteca']),
      rol: aCadena(json['rol']),
    );
  }

  Map<String, dynamic> aJson() => {
        'idMembresia': idMembresia,
        'idDiscoteca': idDiscoteca,
        'discoteca': discoteca,
        'rol': rol,
      };
}

class Usuario {
  const Usuario({
    required this.idUsuario,
    required this.nombre,
    required this.correo,
    required this.esAdministradorGeneral,
    required this.membresias,
  });

  final int idUsuario;
  final String nombre;
  final String correo;
  final bool esAdministradorGeneral;
  final List<Membresia> membresias;

  bool get esDjEnAlguna => membresias.any((m) => m.esDj);

  bool get esAdministradorDeAlguna => membresias.any((m) => m.esAdministrador);

  bool get tienePanel => esAdministradorGeneral || esDjEnAlguna || esAdministradorDeAlguna;

  List<Membresia> get membresiasDj =>
      membresias.where((m) => m.puedePanelDj).toList(growable: false);

  Membresia? membresiaDe(int idDiscoteca) {
    for (final membresia in membresias) {
      if (membresia.idDiscoteca == idDiscoteca) return membresia;
    }
    return null;
  }

  String get iniciales {
    final partes = nombre.trim().split(RegExp(r'\s+'));
    if (partes.isEmpty || partes.first.isEmpty) return '?';
    if (partes.length == 1) return partes.first.substring(0, 1).toUpperCase();
    return (partes.first.substring(0, 1) + partes.last.substring(0, 1)).toUpperCase();
  }

  factory Usuario.desdeJson(Map<String, dynamic> json) {
    final lista = json['membresias'];
    return Usuario(
      idUsuario: aEntero(json['idUsuario']),
      nombre: aCadena(json['nombre']),
      correo: aCadena(json['correo']),
      esAdministradorGeneral: aBooleano(json['esAdministradorGeneral']),
      membresias: lista is List
          ? lista
              .whereType<Map>()
              .map((m) => Membresia.desdeJson(m.cast<String, dynamic>()))
              .toList(growable: false)
          : const [],
    );
  }

  Map<String, dynamic> aJson() => {
        'idUsuario': idUsuario,
        'nombre': nombre,
        'correo': correo,
        'esAdministradorGeneral': esAdministradorGeneral,
        'membresias': membresias.map((m) => m.aJson()).toList(),
      };
}

class SesionAuth {
  const SesionAuth({
    required this.token,
    required this.expira,
    required this.usuario,
  });

  final String token;
  final DateTime? expira;
  final Usuario usuario;

  factory SesionAuth.desdeJson(Map<String, dynamic> json) {
    return SesionAuth(
      token: aCadena(json['token']),
      expira: aFecha(json['expira']),
      usuario: Usuario.desdeJson(aMapa(json['usuario'])),
    );
  }
}

class Perfil {
  const Perfil({
    required this.usuario,
    required this.activo,
    required this.fechaRegistro,
  });

  final Usuario usuario;
  final bool activo;
  final DateTime? fechaRegistro;

  factory Perfil.desdeJson(Map<String, dynamic> json) {
    return Perfil(
      usuario: Usuario.desdeJson(aMapa(json['usuario'])),
      activo: aBooleano(json['activo']),
      fechaRegistro: aFecha(json['fechaRegistro']),
    );
  }
}
