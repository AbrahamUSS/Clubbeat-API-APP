/// Validaciones de formularios alineadas con el backend.
class Validators {
  Validators._();

  static final RegExp _correo = RegExp(r'^[^\s@]+@[^\s@]+\.[^\s@]+$');

  static String? nombre(String? valor) {
    final texto = (valor ?? '').trim();
    if (texto.isEmpty) return 'Escribe tu nombre.';
    if (texto.length > 120) return 'El nombre no puede superar 120 caracteres.';
    return null;
  }

  static String? correo(String? valor) {
    final texto = (valor ?? '').trim();
    if (texto.isEmpty) return 'Escribe tu correo.';
    if (texto.length > 254 || !_correo.hasMatch(texto)) {
      return 'Escribe un correo válido.';
    }
    return null;
  }

  static String? contrasena(String? valor) {
    final texto = valor ?? '';
    if (texto.isEmpty) return 'Escribe tu contraseña.';
    if (texto.length < 8) return 'Usa al menos 8 caracteres.';
    if (texto.length > 128) return 'Usa como máximo 128 caracteres.';
    final tieneLetra = texto.contains(RegExp(r'[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]'));
    final tieneNumero = texto.contains(RegExp(r'\d'));
    if (!tieneLetra || !tieneNumero) {
      return 'Incluye al menos una letra y un número.';
    }
    return null;
  }

  static String? codigoAcceso(String? valor) {
    final texto = normalizarCodigo(valor ?? '');
    if (texto.isEmpty) return 'Escribe el código de la sesión.';
    if (texto.length != 6) return 'El código tiene 6 caracteres.';
    if (!RegExp(r'^[A-HJ-NP-Z2-9]{6}$').hasMatch(texto)) {
      return 'El código contiene caracteres no válidos.';
    }
    return null;
  }

  static String normalizarCodigo(String valor) {
    return valor.toUpperCase().replaceAll(RegExp(r'[\s-]'), '');
  }
}
