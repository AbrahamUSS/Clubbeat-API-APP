import 'package:material_ui/material_ui.dart';

import '../state/desempate_state.dart';

/// Tarjeta de la ronda de desempate compartida por asistente y DJ.
class TarjetaDesempate extends StatelessWidget {
  const TarjetaDesempate({
    super.key,
    required this.estado,
    required this.esDj,
    this.onAbrir,
    this.onVotar,
    this.onCerrar,
  });

  final DesempateState estado;
  final bool esDj;
  final VoidCallback? onAbrir;
  final void Function(int idPropuesta)? onVotar;
  final VoidCallback? onCerrar;

  @override
  Widget build(BuildContext context) {
    if (!estado.hayRonda) {
      if (!esDj) return const SizedBox.shrink();
      return Card(
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Icon(Icons.balance_rounded, color: Theme.of(context).colorScheme.tertiary),
                  const SizedBox(width: 8),
                  Text(
                    'Desempate',
                    style: Theme.of(context).textTheme.titleMedium?.copyWith(
                          fontWeight: FontWeight.w700,
                        ),
                  ),
                ],
              ),
              const SizedBox(height: 6),
              Text(
                'Abre una ronda de 90 segundos entre las propuestas que están empatadas en el primer puesto.',
                style: Theme.of(context).textTheme.bodySmall?.copyWith(
                      color: Theme.of(context).colorScheme.onSurfaceVariant,
                    ),
              ),
              const SizedBox(height: 12),
              FilledButton.tonalIcon(
                onPressed: onAbrir,
                icon: const Icon(Icons.play_arrow_rounded),
                label: const Text('Abrir desempate'),
              ),
            ],
          ),
        ),
      );
    }

    final tema = Theme.of(context);
    final ronda = estado.ronda!;
    final abierta = ronda.abierta;
    final minutos = estado.segundos ~/ 60;
    final segundos = estado.segundos % 60;
    final tiempo =
        '$minutos:${segundos.toString().padLeft(2, '0')}';
    final ganadora = estado.ganadora;

    return Card(
      color: abierta
          ? tema.colorScheme.tertiaryContainer.withValues(alpha: 0.35)
          : tema.colorScheme.surfaceContainerHigh,
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Icon(
                  abierta ? Icons.timer_rounded : Icons.emoji_events_rounded,
                  color: tema.colorScheme.tertiary,
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: Text(
                    abierta ? 'Desempate en curso' : 'Resultado del desempate',
                    style: tema.textTheme.titleMedium?.copyWith(
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                ),
                if (abierta)
                  Container(
                    padding:
                        const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                    decoration: BoxDecoration(
                      color: tema.colorScheme.tertiary,
                      borderRadius: BorderRadius.circular(999),
                    ),
                    child: Text(
                      tiempo,
                      style: TextStyle(
                        color: tema.colorScheme.onTertiary,
                        fontWeight: FontWeight.w800,
                        fontFeatures: const [FontFeature.tabularFigures()],
                      ),
                    ),
                  ),
              ],
            ),
            const SizedBox(height: 10),
            if (!abierta && ganadora != null)
              Container(
                width: double.infinity,
                padding: const EdgeInsets.all(12),
                decoration: BoxDecoration(
                  color: tema.colorScheme.tertiary.withValues(alpha: 0.18),
                  borderRadius: BorderRadius.circular(12),
                ),
                child: Text(
                  'Ganadora: ${ganadora.titulo} — ${ganadora.artista}',
                  style: tema.textTheme.titleSmall?.copyWith(
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
            const SizedBox(height: 8),
            ...estado.candidatas.map(
              (candidata) => Padding(
                padding: const EdgeInsets.only(bottom: 8),
                child: Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            candidata.titulo,
                            style: tema.textTheme.bodyLarge?.copyWith(
                              fontWeight: candidata.ganadora
                                  ? FontWeight.w800
                                  : FontWeight.w500,
                            ),
                          ),
                          Text(
                            candidata.artista,
                            style: tema.textTheme.bodySmall?.copyWith(
                              color: tema.colorScheme.onSurfaceVariant,
                            ),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(width: 8),
                    Text(
                      '${candidata.votos} ${candidata.votos == 1 ? 'voto' : 'votos'}',
                      style: tema.textTheme.labelMedium,
                    ),
                    if (abierta && !esDj && onVotar != null) ...[
                      const SizedBox(width: 8),
                      FilledButton.tonal(
                        onPressed:
                            candidata.miVoto ? null : () => onVotar!(candidata.idPropuesta),
                        child: Text(candidata.miVoto ? 'Votado' : 'Votar'),
                      ),
                    ],
                    if (candidata.ganadora) ...[
                      const SizedBox(width: 8),
                      Icon(Icons.workspace_premium_rounded,
                          color: tema.colorScheme.tertiary),
                    ],
                  ],
                ),
              ),
            ),
            if (abierta && esDj && onCerrar != null)
              Align(
                alignment: Alignment.centerRight,
                child: FilledButton.icon(
                  onPressed: onCerrar,
                  icon: const Icon(Icons.flag_rounded),
                  label: const Text('Cerrar ronda'),
                ),
              ),
          ],
        ),
      ),
    );
  }
}
