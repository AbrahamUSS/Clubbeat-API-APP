import 'package:clubbeat_app/config/theme.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

void main() {
  testWidgets('un botón dentro de un Row no recibe ancho infinito', (
    tester,
  ) async {
    await tester.pumpWidget(
      MaterialApp(
        theme: AppTheme.oscuro(),
        home: Scaffold(
          body: Row(
            children: [
              const Expanded(child: Text('Sala Fase 7')),
              FilledButton(
                onPressed: () {},
                child: const Text('Abrir sesión'),
              ),
            ],
          ),
        ),
      ),
    );

    expect(tester.takeException(), isNull);
    final tamano = tester.getSize(find.byType(FilledButton));
    expect(tamano.width.isFinite, isTrue);
    expect(tamano.height, greaterThanOrEqualTo(52));
  });

  testWidgets('varios botones conviven dentro de un Wrap', (tester) async {
    await tester.pumpWidget(
      MaterialApp(
        theme: AppTheme.oscuro(),
        home: Scaffold(
          body: Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              FilledButton.tonal(
                onPressed: () {},
                child: const Text('Abrir'),
              ),
              OutlinedButton(
                onPressed: () {},
                child: const Text('Cerrar'),
              ),
            ],
          ),
        ),
      ),
    );

    expect(tester.takeException(), isNull);
    expect(find.byType(FilledButton), findsOneWidget);
    expect(find.byType(OutlinedButton), findsOneWidget);
  });
}
