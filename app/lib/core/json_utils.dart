/// Lectura tolerante de JSON: el backend puede omitir campos nulos.
library;

int aEntero(Object? valor) {
  if (valor is int) return valor;
  if (valor is num) return valor.toInt();
  return int.tryParse('$valor') ?? 0;
}

int? aEnteroNulo(Object? valor) {
  if (valor == null) return null;
  if (valor is int) return valor;
  if (valor is num) return valor.toInt();
  return int.tryParse('$valor');
}

String aCadena(Object? valor) => valor is String ? valor : '';

String? aCadenaNula(Object? valor) {
  if (valor is! String) return null;
  final texto = valor.trim();
  return texto.isEmpty ? null : texto;
}

bool aBooleano(Object? valor) => valor == true;

DateTime? aFecha(Object? valor) {
  if (valor is! String || valor.isEmpty) return null;
  return DateTime.tryParse(valor)?.toLocal();
}

Map<String, dynamic> aMapa(Object? valor) {
  if (valor is Map<String, dynamic>) return valor;
  if (valor is Map) return valor.cast<String, dynamic>();
  return const {};
}

List<Map<String, dynamic>> aListaMapas(Object? valor) {
  if (valor is! List) return const [];
  return valor
      .whereType<Map>()
      .map((elemento) => elemento.cast<String, dynamic>())
      .toList(growable: false);
}
