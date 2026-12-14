import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../../models/auth_models.dart';
import '../../state/auth_state.dart';
import '../../widgets/banners.dart';
import '../../widgets/marca_clubbeat.dart';

class HomeScreen extends StatelessWidget {
  const HomeScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthState>();
    final usuario = auth.usuario;
    if (usuario == null) {
      return const Scaffold(
        body: Center(child: CircularProgressIndicator()),
      );
    }

    return Scaffold(
      appBar: AppBar(
        title: const MarcaClubBeat(compacta: true),
        actions: [
          Padding(
            padding: const EdgeInsets.only(right: 8),
            child: PopupMenuButton<String>(
              tooltip: 'Cuenta',
              onSelected: (valor) {
                if (valor == 'salir') {
                  context.read<AuthState>().logout();
                }
              },
              itemBuilder: (context) => const [
                PopupMenuItem(
                  value: 'salir',
                  child: Row(
                    children: [
                      Icon(Icons.logout_rounded),
                      SizedBox(width: 10),
                      Text('Cerrar sesión'),
                    ],
                  ),
                ),
              ],
              child: CircleAvatar(
                backgroundColor: Theme.of(context).colorScheme.primaryContainer,
                child: Text(
                  usuario.iniciales,
                  style: TextStyle(
                    color: Theme.of(context).colorScheme.onPrimaryContainer,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
            ),
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: auth.refrescarPerfil,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 8, 20, 32),
          children: [
            if (auth.aviso != null) ...[
              AvisoBanner(mensaje: auth.aviso!, onCerrar: auth.limpiarAviso),
              const SizedBox(height: 12),
            ],
            if (auth.error != null) ...[
              ErrorBanner(
                mensaje: auth.error!,
                onReintentar: auth.refrescarPerfil,
              ),
              const SizedBox(height: 12),
            ],
            _Bienvenida(usuario: usuario),
            const SizedBox(height: 24),
            _AccionAsistente(
              onPressed: () => context.push('/asistente'),
            ),
            const SizedBox(height: 24),
            _SeccionPaneles(usuario: usuario),
            _SeccionAdministracion(usuario: usuario),
            const SizedBox(height: 24),
            Center(
              child: Text(
                'ClubBeat · fase 7 · ${usuario.correo}',
                style: Theme.of(context).textTheme.bodySmall?.copyWith(
                      color: Theme.of(context).colorScheme.onSurfaceVariant,
                    ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _Bienvenida extends StatelessWidget {
  const _Bienvenida({required this.usuario});

  final Usuario usuario;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    final roles = <String>[
      if (usuario.esAdministradorGeneral) 'Administrador general',
      ...usuario.membresias.map(
        (m) => '${m.rol == 'DJ' ? 'DJ' : 'Admin'} en ${m.discoteca}',
      ),
    ];

    return Container(
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        gradient: LinearGradient(
          colors: [
            tema.colorScheme.primary.withValues(alpha: 0.85),
            tema.colorScheme.secondary.withValues(alpha: 0.7),
          ],
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
        ),
        borderRadius: BorderRadius.circular(24),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Hola, ${usuario.nombre.split(' ').first}',
            style: tema.textTheme.headlineSmall?.copyWith(
              color: Colors.white,
              fontWeight: FontWeight.w800,
            ),
          ),
          const SizedBox(height: 4),
          Text(
            '¿Qué suena hoy?',
            style: tema.textTheme.bodyLarge?.copyWith(
              color: Colors.white.withValues(alpha: 0.85),
            ),
          ),
          if (roles.isNotEmpty) ...[
            const SizedBox(height: 14),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: roles
                  .map(
                    (rol) => Chip(
                      label: Text(rol),
                      backgroundColor: Colors.white.withValues(alpha: 0.18),
                      side: BorderSide.none,
                      labelStyle: const TextStyle(
                        color: Colors.white,
                        fontWeight: FontWeight.w600,
                      ),
                      visualDensity: VisualDensity.compact,
                    ),
                  )
                  .toList(),
            ),
          ],
        ],
      ),
    );
  }
}

class _AccionAsistente extends StatelessWidget {
  const _AccionAsistente({required this.onPressed});

  final VoidCallback onPressed;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(18),
        child: Row(
          children: [
            Container(
              width: 52,
              height: 52,
              decoration: BoxDecoration(
                color: tema.colorScheme.tertiaryContainer,
                borderRadius: BorderRadius.circular(16),
              ),
              child: Icon(
                Icons.qr_code_2_rounded,
                color: tema.colorScheme.onTertiaryContainer,
              ),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Soy asistente',
                    style: tema.textTheme.titleMedium?.copyWith(
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    'Ingresa con el código de la sesión y participa.',
                    style: tema.textTheme.bodySmall?.copyWith(
                      color: tema.colorScheme.onSurfaceVariant,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(width: 8),
            FilledButton(
              onPressed: onPressed,
              style: FilledButton.styleFrom(
                minimumSize: const Size(0, 44),
                padding: const EdgeInsets.symmetric(horizontal: 16),
              ),
              child: const Text('Entrar'),
            ),
          ],
        ),
      ),
    );
  }
}

class _SeccionPaneles extends StatelessWidget {
  const _SeccionPaneles({required this.usuario});

  final Usuario usuario;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    final paneles = usuario.membresiasDj;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          'Tus paneles de DJ',
          style: tema.textTheme.titleMedium?.copyWith(
            fontWeight: FontWeight.w700,
          ),
        ),
        const SizedBox(height: 10),
        if (paneles.isEmpty)
          Card(
            child: Padding(
              padding: const EdgeInsets.all(18),
              child: Row(
                children: [
                  Icon(Icons.headphones_rounded, color: tema.colorScheme.outline),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Text(
                      'Pide al administrador que te asigne a una sala para abrir sesiones.',
                      style: tema.textTheme.bodyMedium?.copyWith(
                        color: tema.colorScheme.onSurfaceVariant,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          )
        else
          ...paneles.map(
            (membresia) => Card(
              margin: const EdgeInsets.only(bottom: 10),
              child: ListTile(
                contentPadding:
                    const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
                leading: CircleAvatar(
                  backgroundColor: tema.colorScheme.primaryContainer,
                  child: Icon(
                    Icons.speaker_rounded,
                    color: tema.colorScheme.onPrimaryContainer,
                  ),
                ),
                title: Text(
                  membresia.discoteca,
                  style: const TextStyle(fontWeight: FontWeight.w700),
                ),
                subtitle: Text(
                  membresia.esDj ? 'DJ responsable' : 'Administrador de la discoteca',
                ),
                trailing: const Icon(Icons.chevron_right_rounded),
                onTap: () => context.push('/dj/${membresia.idDiscoteca}'),
              ),
            ),
          ),
      ],
    );
  }
}

class _SeccionAdministracion extends StatelessWidget {
  const _SeccionAdministracion({required this.usuario});

  final Usuario usuario;

  @override
  Widget build(BuildContext context) {
    final puedeAdministrar =
        usuario.esAdministradorGeneral || usuario.esAdministradorDeAlguna;
    if (!puedeAdministrar) return const SizedBox.shrink();
    final tema = Theme.of(context);

    return Padding(
      padding: const EdgeInsets.only(top: 18),
      child: Card(
        child: ListTile(
          contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
          leading: CircleAvatar(
            backgroundColor: tema.colorScheme.secondaryContainer,
            child: Icon(
              Icons.admin_panel_settings_rounded,
              color: tema.colorScheme.onSecondaryContainer,
            ),
          ),
          title: const Text(
            'Administración',
            style: TextStyle(fontWeight: FontWeight.w700),
          ),
          subtitle: const Text('Salas, membresías y sesiones'),
          trailing: const Icon(Icons.chevron_right_rounded),
          onTap: () => context.push('/admin'),
        ),
      ),
    );
  }
}
