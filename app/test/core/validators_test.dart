import 'package:clubbeat_app/core/validators.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('Validators.nombre', () {
    test('acepta un nombre normal', () {
      expect(Validators.nombre('Ana Torres'), isNull);
    });

    test('rechaza vacío y demasiado largo', () {
      expect(Validators.nombre('   '), isNotNull);
      expect(Validators.nombre('a' * 121), isNotNull);
    });
  });

  group('Validators.correo', () {
    test('acepta correos válidos', () {
      expect(Validators.correo('demo@clubbeat.local'), isNull);
      expect(Validators.correo(' a.b+c@dominio.com '), isNull);
    });

    test('rechaza correos inválidos', () {
      expect(Validators.correo(''), isNotNull);
      expect(Validators.correo('sin-arroba'), isNotNull);
      expect(Validators.correo('a@b'), isNotNull);
      expect(Validators.correo('a b@c.com'), isNotNull);
    });
  });

  group('Validators.contrasena', () {
    test('exige longitud mínima y mezcla de letra y número', () {
      expect(Validators.contrasena('ClubBeat2026'), isNull);
      expect(Validators.contrasena('corta1'), isNotNull);
      expect(Validators.contrasena('solamenteletras'), isNotNull);
      expect(Validators.contrasena('123456789'), isNotNull);
      expect(Validators.contrasena('a' * 129), isNotNull);
    });
  });

  group('código de acceso', () {
    test('normaliza espacios, guiones y mayúsculas', () {
      expect(Validators.normalizarCodigo(' ab-cd 23 '), 'ABCD23');
    });

    test('exige seis caracteres del alfabeto permitido', () {
      expect(Validators.codigoAcceso('ABC234'), isNull);
      expect(Validators.codigoAcceso('ABC23'), isNotNull);
      expect(Validators.codigoAcceso('ABCDEI'), isNotNull);
      expect(Validators.codigoAcceso('ABC-234'), isNull);
    });
  });
}
