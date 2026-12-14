import 'package:material_ui/material_ui.dart';

/// Chip de estado de sesión, propuesta o ronda con color semántico.
class ChipEstado extends StatelessWidget {
  const ChipEstado({super.key, required this.estado});

  final String estado;

  @override
  Widget build(BuildContext context) {
    final esquema = Theme.of(context).colorScheme;
    final (color, texto) = switch (estado) {
      'ACTIVA' || 'ABIERTA' || 'APROBADA' => (esquema.tertiary, _titulo(estado)),
      'PAUSADA' || 'POSPUESTA' => (esquema.secondary, _titulo(estado)),
      'PROGRAMADA' || 'PENDIENTE' => (esquema.primary, _titulo(estado)),
      'FINALIZADA' || 'CERRADA' || 'RECHAZADA' || 'RETIRADA' => (
          esquema.error,
          _titulo(estado),
        ),
      'EN_COLA' || 'REPRODUCIENDOSE' => (esquema.primary, _titulo(estado)),
      _ => (esquema.outline, estado),
    };

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.16),
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: color.withValues(alpha: 0.5)),
      ),
      child: Text(
        texto,
        style: TextStyle(
          color: color,
          fontSize: 12,
          fontWeight: FontWeight.w700,
        ),
      ),
    );
  }

  static String _titulo(String valor) {
    return switch (valor) {
      'ACTIVA' => 'Activa',
      'PAUSADA' => 'Pausada',
      'PROGRAMADA' => 'Programada',
      'FINALIZADA' => 'Finalizada',
      'ABIERTA' => 'Abierta',
      'CERRADA' => 'Cerrada',
      'APROBADA' => 'Aprobada',
      'PENDIENTE' => 'Pendiente',
      'POSPUESTA' => 'Pospuesta',
      'RECHAZADA' => 'Rechazada',
      'RETIRADA' => 'Retirada',
      'EN_COLA' => 'En cola',
      'REPRODUCIENDOSE' => 'Sonando',
      _ => valor,
    };
  }
}
