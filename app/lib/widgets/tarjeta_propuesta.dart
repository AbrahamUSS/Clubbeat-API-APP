import 'package:material_ui/material_ui.dart';

import '../models/propuesta_models.dart';

/// Tarjeta de propuesta usada por el asistente y por el panel del DJ.
class TarjetaPropuesta extends StatelessWidget {
  const TarjetaPropuesta({
    super.key,
    required this.propuesta,
    this.miVoto = false,
    this.onVotar,
    this.acciones = const [],
    this.mostrarPuesto = true,
  });

  final Propuesta propuesta;
  final bool miVoto;
  final VoidCallback? onVotar;
  final List<Widget> acciones;
  final bool mostrarPuesto;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    final destacada = propuesta.puesto == 1 && propuesta.totalVotos > 0;

    return Card(
      margin: const EdgeInsets.only(bottom: 10),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(14, 12, 14, 10),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                if (mostrarPuesto)
                  Container(
                    width: 34,
                    height: 34,
                    alignment: Alignment.center,
                    decoration: BoxDecoration(
                      color: destacada
                          ? tema.colorScheme.primary
                          : tema.colorScheme.surfaceContainerHighest,
                      borderRadius: BorderRadius.circular(10),
                    ),
                    child: Text(
                      '${propuesta.puesto}',
                      style: TextStyle(
                        fontWeight: FontWeight.w800,
                        color: destacada
                            ? tema.colorScheme.onPrimary
                            : tema.colorScheme.onSurfaceVariant,
                      ),
                    ),
                  ),
                if (mostrarPuesto) const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        propuesta.titulo,
                        style: tema.textTheme.titleSmall?.copyWith(
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      Text(
                        propuesta.artista,
                        style: tema.textTheme.bodySmall?.copyWith(
                          color: tema.colorScheme.onSurfaceVariant,
                        ),
                      ),
                      const SizedBox(height: 6),
                      Wrap(
                        spacing: 8,
                        runSpacing: 6,
                        crossAxisAlignment: WrapCrossAlignment.center,
                        children: [
                          _Etiqueta(
                            icono: Icons.how_to_vote_rounded,
                            texto:
                                '${propuesta.totalVotos} ${propuesta.totalVotos == 1 ? 'voto' : 'votos'}',
                          ),
                          _Etiqueta(
                            icono: Icons.circle,
                            texto: propuesta.etiquetaEstado,
                            color: tema.colorScheme.secondary,
                          ),
                          if (propuesta.empate)
                            _Etiqueta(
                              icono: Icons.balance_rounded,
                              texto: 'Empate',
                              color: tema.colorScheme.tertiary,
                            ),
                          if (!propuesta.votacionAbierta)
                            _Etiqueta(
                              icono: Icons.lock_clock_rounded,
                              texto: 'Votación congelada',
                              color: tema.colorScheme.error,
                            ),
                        ],
                      ),
                    ],
                  ),
                ),
                if (onVotar != null) ...[
                  const SizedBox(width: 8),
                  FilledButton.tonalIcon(
                    onPressed: miVoto ? null : onVotar,
                    icon: Icon(
                      miVoto ? Icons.check_circle_rounded : Icons.thumb_up_alt_rounded,
                      size: 18,
                    ),
                    label: Text(miVoto ? 'Votado' : 'Votar'),
                    style: FilledButton.styleFrom(
                      minimumSize: const Size(0, 40),
                      padding: const EdgeInsets.symmetric(horizontal: 12),
                    ),
                  ),
                ],
              ],
            ),
            if (acciones.isNotEmpty) ...[
              const SizedBox(height: 8),
              Wrap(spacing: 6, runSpacing: 6, children: acciones),
            ],
          ],
        ),
      ),
    );
  }
}

class _Etiqueta extends StatelessWidget {
  const _Etiqueta({required this.icono, required this.texto, this.color});

  final IconData icono;
  final String texto;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    final tono = color ?? tema.colorScheme.onSurfaceVariant;
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Icon(icono, size: 13, color: tono),
        const SizedBox(width: 4),
        Text(
          texto,
          style: tema.textTheme.labelSmall?.copyWith(color: tono),
        ),
      ],
    );
  }
}
