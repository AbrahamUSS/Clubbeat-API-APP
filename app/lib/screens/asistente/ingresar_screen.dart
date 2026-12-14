import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../../core/api_exception.dart';
import '../../core/validators.dart';
import '../../services/sesion_service.dart';
import '../../widgets/banners.dart';
import '../../widgets/marca_clubbeat.dart';

class IngresarScreen extends StatefulWidget {
  const IngresarScreen({super.key});

  @override
  State<IngresarScreen> createState() => _IngresarScreenState();
}

class _IngresarScreenState extends State<IngresarScreen> {
  final _codigo = TextEditingController();
  final _formulario = GlobalKey<FormState>();
  bool _entrando = false;
  String? _error;

  @override
  void dispose() {
    _codigo.dispose();
    super.dispose();
  }

  Future<void> _ingresar() async {
    FocusScope.of(context).unfocus();
    if (!(_formulario.currentState?.validate() ?? false)) return;
    setState(() {
      _entrando = true;
      _error = null;
    });
    try {
      final resultado = await context.read<SesionService>().ingresar(
            Validators.normalizarCodigo(_codigo.text),
          );
      if (!mounted) return;
      if (resultado.esReingreso) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Volviste a ${resultado.nombreSesion}.')),
        );
      }
      context.push('/asistente/sesion/${resultado.idSesion}');
    } on ApiException catch (excepcion) {
      if (!mounted) return;
      setState(() => _error = excepcion.mensaje);
    } finally {
      if (mounted) setState(() => _entrando = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);

    return Scaffold(
      appBar: AppBar(
        leading: IconButton(
          icon: const Icon(Icons.arrow_back_rounded),
          onPressed: () => context.pop(),
        ),
        title: const MarcaClubBeat(compacta: true),
      ),
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 430),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Container(
                    width: 72,
                    height: 72,
                    decoration: BoxDecoration(
                      gradient: LinearGradient(
                        colors: [
                          tema.colorScheme.primary,
                          tema.colorScheme.secondary,
                        ],
                      ),
                      borderRadius: BorderRadius.circular(22),
                    ),
                    child: const Icon(
                      Icons.qr_code_scanner_rounded,
                      size: 38,
                      color: Colors.white,
                    ),
                  ),
                  const SizedBox(height: 22),
                  Text(
                    'Entra a la sesión',
                    style: tema.textTheme.headlineSmall?.copyWith(
                      fontWeight: FontWeight.w800,
                    ),
                  ),
                  const SizedBox(height: 6),
                  Text(
                    'Pide al DJ el código de 6 caracteres que aparece en su panel. No importan los espacios ni las mayúsculas.',
                    style: tema.textTheme.bodyMedium?.copyWith(
                      color: tema.colorScheme.onSurfaceVariant,
                    ),
                  ),
                  const SizedBox(height: 24),
                  if (_error != null) ...[
                    ErrorBanner(mensaje: _error!),
                    const SizedBox(height: 14),
                  ],
                  Form(
                    key: _formulario,
                    child: TextFormField(
                      controller: _codigo,
                      textAlign: TextAlign.center,
                      textCapitalization: TextCapitalization.characters,
                      style: tema.textTheme.headlineSmall?.copyWith(
                        letterSpacing: 10,
                        fontWeight: FontWeight.w800,
                      ),
                      inputFormatters: [
                        FilteringTextInputFormatter.allow(RegExp(r'[a-zA-Z0-9\s-]')),
                        LengthLimitingTextInputFormatter(9),
                      ],
                      validator: Validators.codigoAcceso,
                      onFieldSubmitted: (_) => _ingresar(),
                      decoration: const InputDecoration(
                        labelText: 'Código de acceso',
                        hintText: 'ABC234',
                        prefixIcon: Icon(Icons.key_rounded),
                      ),
                    ),
                  ),
                  const SizedBox(height: 18),
                  FilledButton.icon(
                    onPressed: _entrando ? null : _ingresar,
                    icon: _entrando
                        ? const SizedBox(
                            width: 20,
                            height: 20,
                            child: CircularProgressIndicator(strokeWidth: 2),
                          )
                        : const Icon(Icons.login_rounded),
                    label: Text(_entrando ? 'Entrando…' : 'Entrar a la sesión'),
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
