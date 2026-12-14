import 'dart:convert';

import 'package:clubbeat_app/models/auth_models.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  const jsonUsuario = {
    'idUsuario': 7,
    'nombre': 'Ana Torres',
    'correo': 'ana@clubbeat.local',
    'esAdministradorGeneral': false,
    'membresias': [
      {
        'idMembresia': 1,
        'idDiscoteca': 2,
        'discoteca': 'ClubBeat Demo',
        'rol': 'DJ',
      },
      {
        'idMembresia': 2,
        'idDiscoteca': 3,
        'discoteca': 'Otra Sala',
        'rol': 'ADMIN',
      },
    ],
  };

  group('Usuario', () {
    test('lee membresías y calcula roles', () {
      final usuario = Usuario.desdeJson(Map<String, dynamic>.from(jsonUsuario));

      expect(usuario.idUsuario, 7);
      expect(usuario.nombre, 'Ana Torres');
      expect(usuario.membresias, hasLength(2));
      expect(usuario.esDjEnAlguna, isTrue);
      expect(usuario.esAdministradorDeAlguna, isTrue);
      expect(usuario.tienePanel, isTrue);
      expect(usuario.membresiasDj, hasLength(2));
      expect(usuario.membresiaDe(2)?.rol, 'DJ');
      expect(usuario.membresiaDe(99), isNull);
      expect(usuario.iniciales, 'AT');
    });

    test('tolera un JSON incompleto', () {
      final usuario = Usuario.desdeJson(const {'nombre': 'Solo'});

      expect(usuario.idUsuario, 0);
      expect(usuario.correo, '');
      expect(usuario.membresias, isEmpty);
      expect(usuario.tienePanel, isFalse);
      expect(usuario.iniciales, 'S');
    });

    test('sobrevive al viaje JSON del almacenamiento', () {
      final usuario = Usuario.desdeJson(Map<String, dynamic>.from(jsonUsuario));
      final copia = Usuario.desdeJson(
        jsonDecode(jsonEncode(usuario.aJson())) as Map<String, dynamic>,
      );

      expect(copia.aJson(), usuario.aJson());
    });
  });

  group('SesionAuth y Perfil', () {
    test('SesionAuth lee token, expiración y usuario', () {
      final sesion = SesionAuth.desdeJson(const {
        'token': 'abc.def.ghi',
        'expira': '2026-12-31T23:59:59Z',
        'usuario': jsonUsuario,
      });

      expect(sesion.token, 'abc.def.ghi');
      expect(sesion.expira, isNotNull);
      expect(sesion.usuario.correo, 'ana@clubbeat.local');
    });

    test('Perfil lee el estado de la cuenta', () {
      final perfil = Perfil.desdeJson(const {
        'usuario': jsonUsuario,
        'activo': true,
        'fechaRegistro': '2026-01-02T03:04:05Z',
      });

      expect(perfil.activo, isTrue);
      expect(perfil.usuario.nombre, 'Ana Torres');
      expect(perfil.fechaRegistro, isNotNull);
    });
  });
}
