import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../../core/validators.dart';
import '../../state/auth_state.dart';
import '../../widgets/banners.dart';
import '../../widgets/marca_clubbeat.dart';

class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key});

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _formulario = GlobalKey<FormState>();
  final _correo = TextEditingController();
  final _contrasena = TextEditingController();
  bool _verContrasena = false;

  @override
  void dispose() {
    _correo.dispose();
    _contrasena.dispose();
    super.dispose();
  }

  Future<void> _entrar() async {
    FocusScope.of(context).unfocus();
    if (!(_formulario.currentState?.validate() ?? false)) return;
    final auth = context.read<AuthState>();
    final ok = await auth.login(_correo.text, _contrasena.text);
    if (!mounted) return;
    if (ok) {
      context.go('/inicio');
    }
  }

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthState>();
    final tema = Theme.of(context);

    return Scaffold(
      body: Container(
        decoration: const BoxDecoration(
          gradient: LinearGradient(
            colors: [Color(0xFF0D0B14), Color(0xFF1A1029)],
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
          ),
        ),
        child: SafeArea(
          child: Center(
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(24),
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 430),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    const MarcaClubBeat(),
                    const SizedBox(height: 40),
                    Text(
                      'Bienvenido de vuelta',
                      style: tema.textTheme.headlineSmall?.copyWith(
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    const SizedBox(height: 6),
                    Text(
                      'Entra para seguir la noche desde dentro.',
                      style: tema.textTheme.bodyMedium?.copyWith(
                        color: tema.colorScheme.onSurfaceVariant,
                      ),
                    ),
                    const SizedBox(height: 24),
                    if (auth.aviso != null) ...[
                      AvisoBanner(
                        mensaje: auth.aviso!,
                        onCerrar: auth.limpiarAviso,
                      ),
                      const SizedBox(height: 12),
                    ],
                    if (auth.error != null) ...[
                      ErrorBanner(mensaje: auth.error!),
                      const SizedBox(height: 12),
                    ],
                    Form(
                      key: _formulario,
                      child: Column(
                        children: [
                          TextFormField(
                            controller: _correo,
                            keyboardType: TextInputType.emailAddress,
                            textInputAction: TextInputAction.next,
                            autofillHints: const [AutofillHints.email],
                            validator: Validators.correo,
                            decoration: const InputDecoration(
                              labelText: 'Correo',
                              hintText: 'tu@correo.com',
                              prefixIcon: Icon(Icons.alternate_email_rounded),
                            ),
                          ),
                          const SizedBox(height: 14),
                          TextFormField(
                            controller: _contrasena,
                            obscureText: !_verContrasena,
                            textInputAction: TextInputAction.done,
                            autofillHints: const [AutofillHints.password],
                            validator: (valor) =>
                                (valor ?? '').isEmpty ? 'Escribe tu contraseña.' : null,
                            onFieldSubmitted: (_) => _entrar(),
                            decoration: InputDecoration(
                              labelText: 'Contraseña',
                              prefixIcon: const Icon(Icons.lock_outline_rounded),
                              suffixIcon: IconButton(
                                tooltip: _verContrasena
                                    ? 'Ocultar contraseña'
                                    : 'Mostrar contraseña',
                                onPressed: () => setState(
                                  () => _verContrasena = !_verContrasena,
                                ),
                                icon: Icon(
                                  _verContrasena
                                      ? Icons.visibility_off_rounded
                                      : Icons.visibility_rounded,
                                ),
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(height: 22),
                    FilledButton.icon(
                      onPressed: auth.ocupado ? null : _entrar,
                      icon: auth.ocupado
                          ? const SizedBox(
                              width: 20,
                              height: 20,
                              child: CircularProgressIndicator(strokeWidth: 2),
                            )
                          : const Icon(Icons.login_rounded),
                      label: Text(auth.ocupado ? 'Entrando…' : 'Entrar'),
                    ),
                    const SizedBox(height: 10),
                    TextButton(
                      onPressed: auth.ocupado
                          ? null
                          : () => context.push('/registro'),
                      child: const Text('¿No tienes cuenta? Crear una'),
                    ),
                    const SizedBox(height: 18),
                    _TarjetaDemo(
                      onUsar: () {
                        _correo.text = 'demo@clubbeat.local';
                        _contrasena.text = 'ClubBeat2026';
                      },
                    ),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _TarjetaDemo extends StatelessWidget {
  const _TarjetaDemo({required this.onUsar});

  final VoidCallback onUsar;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: tema.colorScheme.surfaceContainerHighest.withValues(alpha: 0.55),
        borderRadius: BorderRadius.circular(14),
        border: Border.all(
          color: tema.colorScheme.outlineVariant.withValues(alpha: 0.4),
        ),
      ),
      child: Row(
        children: [
          Icon(Icons.science_outlined, color: tema.colorScheme.tertiary),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Cuenta de demostración',
                  style: tema.textTheme.labelLarge,
                ),
                const SizedBox(height: 2),
                Text(
                  'demo@clubbeat.local · ClubBeat2026',
                  style: tema.textTheme.bodySmall?.copyWith(
                    color: tema.colorScheme.onSurfaceVariant,
                  ),
                ),
              ],
            ),
          ),
          TextButton(onPressed: onUsar, child: const Text('Usar')),
        ],
      ),
    );
  }
}
