import 'package:material_ui/material_ui.dart';

/// Mensaje de error con acción opcional de reintento.
class ErrorBanner extends StatelessWidget {
  const ErrorBanner({super.key, required this.mensaje, this.onReintentar});

  final String mensaje;
  final VoidCallback? onReintentar;

  @override
  Widget build(BuildContext context) {
    final esquema = Theme.of(context).colorScheme;
    return Container(
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: esquema.errorContainer,
        borderRadius: BorderRadius.circular(12),
      ),
      child: Row(
        children: [
          Icon(Icons.error_outline_rounded, color: esquema.onErrorContainer),
          const SizedBox(width: 10),
          Expanded(
            child: Text(
              mensaje,
              style: TextStyle(color: esquema.onErrorContainer),
            ),
          ),
          if (onReintentar != null)
            TextButton(
              onPressed: onReintentar,
              child: const Text('Reintentar'),
            ),
        ],
      ),
    );
  }
}

/// Variante informativa (no error) para avisos de sesión.
class AvisoBanner extends StatelessWidget {
  const AvisoBanner({super.key, required this.mensaje, this.onCerrar});

  final String mensaje;
  final VoidCallback? onCerrar;

  @override
  Widget build(BuildContext context) {
    final esquema = Theme.of(context).colorScheme;
    return Container(
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: esquema.tertiaryContainer,
        borderRadius: BorderRadius.circular(12),
      ),
      child: Row(
        children: [
          Icon(Icons.info_outline_rounded, color: esquema.onTertiaryContainer),
          const SizedBox(width: 10),
          Expanded(
            child: Text(
              mensaje,
              style: TextStyle(color: esquema.onTertiaryContainer),
            ),
          ),
          if (onCerrar != null)
            IconButton(
              onPressed: onCerrar,
              icon: const Icon(Icons.close_rounded),
              color: esquema.onTertiaryContainer,
            ),
        ],
      ),
    );
  }
}
