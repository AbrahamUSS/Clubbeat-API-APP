import 'package:material_ui/material_ui.dart';

/// Tema Material 3 de ClubBeat: oscuro por defecto y con acentos neón.
class AppTheme {
  AppTheme._();

  static const Color violeta = Color(0xFF8B5CF6);
  static const Color magenta = Color(0xFFEC4899);
  static const Color cian = Color(0xFF22D3EE);

  static ThemeData oscuro() {
    final esquema = ColorScheme.fromSeed(
      seedColor: violeta,
      brightness: Brightness.dark,
    ).copyWith(
      primary: violeta,
      secondary: magenta,
      tertiary: cian,
      surface: const Color(0xFF15121F),
    );

    return _base(esquema).copyWith(
      scaffoldBackgroundColor: const Color(0xFF0D0B14),
      appBarTheme: const AppBarTheme(
        backgroundColor: Color(0xFF0D0B14),
        centerTitle: false,
        elevation: 0,
      ),
      navigationBarTheme: NavigationBarThemeData(
        backgroundColor: const Color(0xFF15121F),
        indicatorColor: violeta.withValues(alpha: 0.25),
      ),
      cardTheme: CardThemeData(
        color: const Color(0xFF1B1728),
        elevation: 0,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
      ),
    );
  }

  static ThemeData claro() {
    final esquema = ColorScheme.fromSeed(seedColor: violeta);
    return _base(esquema).copyWith(
      cardTheme: CardThemeData(
        elevation: 0,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
      ),
    );
  }

  static ThemeData _base(ColorScheme esquema) {
    return ThemeData(
      colorScheme: esquema,
      useMaterial3: true,
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide.none,
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide.none,
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: esquema.primary, width: 1.4),
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          minimumSize: const Size(64, 52),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(14),
          ),
          textStyle: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600),
        ),
      ),
      snackBarTheme: _snackBarTheme(esquema),
    );
  }

  static SnackBarThemeData _snackBarTheme(ColorScheme esquema) {
    return SnackBarThemeData(
      behavior: SnackBarBehavior.floating,
      backgroundColor: esquema.surfaceContainerHighest,
      contentTextStyle: TextStyle(color: esquema.onSurface),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
    );
  }
}
