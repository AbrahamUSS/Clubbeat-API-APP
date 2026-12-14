import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../../core/validators.dart';
import '../../state/auth_state.dart';
import '../../widgets/banners.dart';
import '../../widgets/marca_clubbeat.dart';

class RegistroScreen extends StatefulWidget {
  const RegistroScreen({super.key});

  @override
  State<RegistroScreen> createState() => _RegistroScreenState();
}

class _RegistroScreenState extends State<RegistroScreen> {
  final _formulario = GlobalKey<FormState>();
  final _nombre = TextEditingController();
  final _correo = TextEditingController();
  final _contrasena = TextEditingController();
  final _confirmar = TextEditingController();
  bool _verContrasena = false;

  @override
  void dispose() {
    _nombre.dispose();
    _correo.dispose();
    _contrasena.dispose();
    _confirmar.dispose();
    super.dispose();
  }

  Future<void> _crearCuenta() async {
    FocusScope.of(context).unfocus();
    if (!(_formulario.currentState?.validate() ?? false)) return;
    final auth = context.read<AuthState>();
    final ok = await auth.registrar(
      _nombre.text,
      _correo.text,
      _contrasena.text,
    );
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
      appBar: AppBar(
        leading: IconButton(
          icon: const Icon(Icons.arrow_back_rounded),
          onPressed: () => context.pop(),
        ),
      ),
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.fromLTRB(24, 8, 24, 24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 430),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  const MarcaClubBeat(compacta: true),
                  const SizedBox(height: 28),
                  Text(
                    'Crea tu cuenta',
                    style: tema.textTheme.headlineSmall?.copyWith(
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  const SizedBox(height: 6),
                  Text(
                    'Tu pase para proponer, votar y vivir la sesión.',
                    style: tema.textTheme.bodyMedium?.copyWith(
                      color: tema.colorScheme.onSurfaceVariant,
                    ),
                  ),
                  const SizedBox(height: 24),
                  if (auth.error != null) ...[
                    ErrorBanner(mensaje: auth.error!),
                    const SizedBox(height: 12),
                  ],
                  Form(
                    key: _formulario,
                    child: Column(
                      children: [
                        TextFormField(
                          controller: _nombre,
                          textCapitalization: TextCapitalization.words,
                          textInputAction: TextInputAction.next,
                          validator: Validators.nombre,
                          decoration: const InputDecoration(
                            labelText: 'Nombre',
                            prefixIcon: Icon(Icons.person_outline_rounded),
                          ),
                        ),
                        const SizedBox(height: 14),
                        TextFormField(
                          controller: _correo,
                          keyboardType: TextInputType.emailAddress,
                          textInputAction: TextInputAction.next,
                          validator: Validators.correo,
                          decoration: const InputDecoration(
                            labelText: 'Correo',
                            prefixIcon: Icon(Icons.alternate_email_rounded),
                          ),
                        ),
                        const SizedBox(height: 14),
                        TextFormField(
                          controller: _contrasena,
                          obscureText: !_verContrasena,
                          textInputAction: TextInputAction.next,
                          validator: Validators.contrasena,
                          decoration: InputDecoration(
                            labelText: 'Contraseña',
                            helperText: 'Mínimo 8 caracteres, con letras y números.',
                            prefixIcon: const Icon(Icons.lock_outline_rounded),
                            suffixIcon: IconButton(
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
                        const SizedBox(height: 14),
                        TextFormField(
                          controller: _confirmar,
                          obscureText: !_verContrasena,
                          textInputAction: TextInputAction.done,
                          validator: (valor) => valor != _contrasena.text
                              ? 'Las contraseñas no coinciden.'
                              : null,
                          onFieldSubmitted: (_) => _crearCuenta(),
                          decoration: const InputDecoration(
                            labelText: 'Repite la contraseña',
                            prefixIcon: Icon(Icons.verified_user_outlined),
                          ),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 22),
                  FilledButton.icon(
                    onPressed: auth.ocupado ? null : _crearCuenta,
                    icon: auth.ocupado
                        ? const SizedBox(
                            width: 20,
                            height: 20,
                            child: CircularProgressIndicator(strokeWidth: 2),
                          )
                        : const Icon(Icons.person_add_alt_1_rounded),
                    label: Text(auth.ocupado ? 'Creando cuenta…' : 'Crear cuenta'),
                  ),
                  const SizedBox(height: 10),
                  TextButton(
                    onPressed: auth.ocupado ? null : () => context.pop(),
                    child: const Text('Ya tengo cuenta'),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}
