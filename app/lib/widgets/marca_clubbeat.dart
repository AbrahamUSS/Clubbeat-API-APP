import 'package:material_ui/material_ui.dart';

import '../config/theme.dart';

/// Marca de ClubBeat usada en login, splash y cabeceras.
class MarcaClubBeat extends StatelessWidget {
  const MarcaClubBeat({super.key, this.compacta = false});

  final bool compacta;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Container(
          width: compacta ? 38 : 54,
          height: compacta ? 38 : 54,
          decoration: BoxDecoration(
            gradient: const LinearGradient(
              colors: [AppTheme.violeta, AppTheme.magenta],
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
            ),
            borderRadius: BorderRadius.circular(compacta ? 12 : 18),
            boxShadow: [
              BoxShadow(
                color: AppTheme.violeta.withValues(alpha: 0.35),
                blurRadius: 18,
                offset: const Offset(0, 6),
              ),
            ],
          ),
          alignment: Alignment.center,
          child: Icon(
            Icons.graphic_eq_rounded,
            size: compacta ? 22 : 32,
            color: Colors.white,
          ),
        ),
        SizedBox(width: compacta ? 10 : 16),
        Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(
              'ClubBeat',
              style: (compacta
                      ? tema.textTheme.titleLarge
                      : tema.textTheme.headlineMedium)
                  ?.copyWith(
                fontWeight: FontWeight.w800,
                letterSpacing: -0.5,
              ),
            ),
            if (!compacta)
              Text(
                'La noche suena mejor en equipo',
                style: tema.textTheme.bodyMedium?.copyWith(
                  color: tema.colorScheme.onSurfaceVariant,
                ),
              ),
          ],
        ),
      ],
    );
  }
}
