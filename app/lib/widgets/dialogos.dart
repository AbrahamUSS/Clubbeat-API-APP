import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import '../models/sesion_models.dart';

void mostrarSnack(BuildContext context, String mensaje, {bool error = false}) {
  final esquema = Theme.of(context).colorScheme;
  ScaffoldMessenger.of(context).showSnackBar(
    SnackBar(
      content: Text(mensaje),
      backgroundColor: error ? esquema.errorContainer : null,
      showCloseIcon: true,
    ),
  );
}

Future<bool> confirmar(
  BuildContext context, {
  required String titulo,
  required String mensaje,
  String etiqueta = 'Confirmar',
  bool destructivo = false,
}) async {
  final resultado = await showDialog<bool>(
    context: context,
    builder: (context) => AlertDialog(
      title: Text(titulo),
      content: Text(mensaje),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(context).pop(false),
          child: const Text('Cancelar'),
        ),
        FilledButton(
          onPressed: () => Navigator.of(context).pop(true),
          style: destructivo
              ? FilledButton.styleFrom(
                  backgroundColor: Theme.of(context).colorScheme.error,
                  foregroundColor: Theme.of(context).colorScheme.onError,
                )
              : null,
          child: Text(etiqueta),
        ),
      ],
    ),
  );
  return resultado ?? false;
}

Future<String?> pedirMotivo(
  BuildContext context, {
  required String titulo,
  required String etiqueta,
}) async {
  var texto = '';
  final resultado = await showDialog<String>(
    context: context,
    builder: (context) => AlertDialog(
      title: Text(titulo),
      content: TextFormField(
        autofocus: true,
        maxLength: 500,
        maxLines: 3,
        onChanged: (valor) => texto = valor,
        decoration: const InputDecoration(
          labelText: 'Motivo',
          hintText: 'Explica brevemente la decisión',
        ),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(context).pop(),
          child: const Text('Cancelar'),
        ),
        FilledButton(
          onPressed: () {
            final motivo = texto.trim();
            if (motivo.isEmpty) return;
            Navigator.of(context).pop(motivo);
          },
          child: Text(etiqueta),
        ),
      ],
    ),
  );
  return resultado;
}

Future<void> mostrarCodigo(
  BuildContext context,
  CodigoAcceso codigo, {
  required String titulo,
}) async {
  await showDialog<void>(
    context: context,
    builder: (context) {
      final tema = Theme.of(context);
      final minutos = codigo.expira?.difference(DateTime.now()).inMinutes;
      return AlertDialog(
        title: Text(titulo),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(
              'Comparte este código con los asistentes',
              style: tema.textTheme.bodyMedium?.copyWith(
                color: tema.colorScheme.onSurfaceVariant,
              ),
            ),
            const SizedBox(height: 16),
            Container(
              width: double.infinity,
              padding: const EdgeInsets.symmetric(vertical: 18),
              decoration: BoxDecoration(
                color: tema.colorScheme.primaryContainer,
                borderRadius: BorderRadius.circular(16),
              ),
              alignment: Alignment.center,
              child: SelectableText(
                codigo.codigo,
                style: tema.textTheme.headlineMedium?.copyWith(
                  fontWeight: FontWeight.w800,
                  letterSpacing: 8,
                  color: tema.colorScheme.onPrimaryContainer,
                ),
              ),
            ),
            const SizedBox(height: 12),
            if (codigo.expira != null)
              Text(
                minutos == null
                    ? 'Vigente hasta ${_hora(codigo.expira!)}'
                    : 'Vigente por ${minutos < 1 ? 'menos de 1 minuto' : '$minutos minutos'}',
                style: tema.textTheme.bodySmall?.copyWith(
                  color: tema.colorScheme.onSurfaceVariant,
                ),
              ),
          ],
        ),
        actions: [
          TextButton.icon(
            onPressed: () async {
              await Clipboard.setData(ClipboardData(text: codigo.codigo));
            },
            icon: const Icon(Icons.copy_rounded),
            label: const Text('Copiar'),
          ),
          FilledButton(
            onPressed: () => Navigator.of(context).pop(),
            child: const Text('Listo'),
          ),
        ],
      );
    },
  );
}

String _hora(DateTime fecha) {
  final local = fecha.toLocal();
  final hh = local.hour.toString().padLeft(2, '0');
  final mm = local.minute.toString().padLeft(2, '0');
  return '$hh:$mm';
}
