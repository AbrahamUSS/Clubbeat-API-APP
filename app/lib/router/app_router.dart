import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../screens/admin/panel_admin_screen.dart';
import '../screens/asistente/ingresar_screen.dart';
import '../screens/asistente/sesion_asistente_screen.dart';
import '../screens/auth/login_screen.dart';
import '../screens/auth/registro_screen.dart';
import '../screens/dj/panel_dj_screen.dart';
import '../screens/dj/panel_sesion_dj_screen.dart';
import '../screens/home/home_screen.dart';
import '../screens/splash_screen.dart';
import '../state/auth_state.dart';

GoRouter crearRouter(AuthState auth) {
  return GoRouter(
    initialLocation: '/inicio',
    refreshListenable: auth,
    redirect: (context, state) {
      final ubicacion = state.matchedLocation;
      final enAuth = ubicacion == '/login' || ubicacion == '/registro';
      final enSplash = ubicacion == '/cargando';

      switch (auth.estado) {
        case EstadoAuth.inicial:
          return enSplash ? null : '/cargando';
        case EstadoAuth.noAutenticado:
          return enAuth ? null : '/login';
        case EstadoAuth.autenticado:
          if (enAuth || enSplash) return '/inicio';
          return null;
      }
    },
    routes: [
      GoRoute(
        path: '/cargando',
        builder: (context, state) => const SplashScreen(),
      ),
      GoRoute(
        path: '/login',
        builder: (context, state) => const LoginScreen(),
      ),
      GoRoute(
        path: '/registro',
        builder: (context, state) => const RegistroScreen(),
      ),
      GoRoute(
        path: '/inicio',
        builder: (context, state) => const HomeScreen(),
      ),
      GoRoute(
        path: '/asistente',
        builder: (context, state) => const IngresarScreen(),
      ),
      GoRoute(
        path: '/asistente/sesion/:idSesion',
        builder: (context, state) => SesionAsistenteScreen(
          idSesion: _entero(state.pathParameters['idSesion']),
        ),
      ),
      GoRoute(
        path: '/dj/sesion/:idSesion',
        builder: (context, state) => PanelSesionDjScreen(
          idSesion: _entero(state.pathParameters['idSesion']),
        ),
      ),
      GoRoute(
        path: '/dj/:idDiscoteca',
        builder: (context, state) => PanelDjScreen(
          idDiscoteca: _entero(state.pathParameters['idDiscoteca']),
        ),
      ),
      GoRoute(
        path: '/admin',
        builder: (context, state) => const PanelAdminScreen(),
      ),
    ],
    errorBuilder: (context, state) => Scaffold(
      appBar: AppBar(title: const Text('No encontrado')),
      body: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Icon(Icons.explore_off_rounded, size: 56),
            const SizedBox(height: 12),
            Text('No existe la ruta ${state.uri}'),
            const SizedBox(height: 16),
            FilledButton(
              onPressed: () => context.go('/inicio'),
              child: const Text('Volver al inicio'),
            ),
          ],
        ),
      ),
    ),
  );
}

int _entero(String? valor) => int.tryParse(valor ?? '') ?? 0;
