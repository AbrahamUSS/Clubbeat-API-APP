import 'dart:async';

import 'package:material_ui/material_ui.dart';

import '../core/api_exception.dart';
import '../models/propuesta_models.dart';
import '../services/propuesta_service.dart';

/// Hoja de búsqueda y alta rápida de canciones.
///
/// Devuelve el `idCancion` elegido o creado.
class BuscarCancionSheet extends StatefulWidget {
  const BuscarCancionSheet({super.key, required this.servicio});

  final PropuestaService servicio;

  @override
  State<BuscarCancionSheet> createState() => _BuscarCancionSheetState();
}

class _BuscarCancionSheetState extends State<BuscarCancionSheet> {
  final _texto = TextEditingController();
  Timer? _debounce;
  List<Cancion> _resultados = const [];
  bool _buscando = false;
  String? _error;
  int _generacion = 0;

  @override
  void initState() {
    super.initState();
    _buscar('');
  }

  @override
  void dispose() {
    _debounce?.cancel();
    _texto.dispose();
    super.dispose();
  }

  void _alCambiar(String valor) {
    _debounce?.cancel();
    _debounce = Timer(const Duration(milliseconds: 350), () => _buscar(valor));
  }

  Future<void> _buscar(String texto) async {
    final generacion = ++_generacion;
    setState(() {
      _buscando = true;
      _error = null;
    });
    try {
      final resultados = await widget.servicio.buscarCanciones(texto, limite: 30);
      if (!mounted || generacion != _generacion) return;
      setState(() => _resultados = resultados);
    } on ApiException catch (excepcion) {
      if (!mounted || generacion != _generacion) return;
      setState(() => _error = excepcion.mensaje);
    } finally {
      if (mounted && generacion == _generacion) {
        setState(() => _buscando = false);
      }
    }
  }

  Future<void> _agregarCancion() async {
    final separado = _texto.text.split(RegExp(r'\s+-\s+'));
    var titulo = separado.length > 1 ? separado.first : _texto.text.trim();
    var artista = separado.length > 1 ? separado.sublist(1).join(' - ') : '';
    final formulario = GlobalKey<FormState>();
    String? error;

    final creada = await showDialog<int>(
      context: context,
      builder: (context) => StatefulBuilder(
        builder: (context, cambiarEstado) => AlertDialog(
          title: const Text('Agregar canción'),
          content: Form(
            key: formulario,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                TextFormField(
                  initialValue: titulo,
                  autofocus: true,
                  textCapitalization: TextCapitalization.sentences,
                  onChanged: (valor) => titulo = valor,
                  validator: (valor) => (valor ?? '').trim().isEmpty
                      ? 'Escribe el título.'
                      : null,
                  decoration: const InputDecoration(labelText: 'Título'),
                ),
                const SizedBox(height: 12),
                TextFormField(
                  initialValue: artista,
                  textCapitalization: TextCapitalization.words,
                  onChanged: (valor) => artista = valor,
                  validator: (valor) => (valor ?? '').trim().isEmpty
                      ? 'Escribe el artista.'
                      : null,
                  decoration: const InputDecoration(labelText: 'Artista'),
                ),
                if (error != null) ...[
                  const SizedBox(height: 10),
                  Text(
                    error!,
                    style: TextStyle(
                      color: Theme.of(context).colorScheme.error,
                    ),
                  ),
                ],
              ],
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.of(context).pop(),
              child: const Text('Cancelar'),
            ),
            FilledButton(
              onPressed: () async {
                if (!(formulario.currentState?.validate() ?? false)) return;
                try {
                  final id = await widget.servicio.crearCancion(
                    titulo: titulo.trim(),
                    artista: artista.trim(),
                  );
                  if (context.mounted) Navigator.of(context).pop(id);
                } on ApiException catch (excepcion) {
                  cambiarEstado(() => error = excepcion.mensaje);
                }
              },
              child: const Text('Agregar'),
            ),
          ],
        ),
      ),
    );
    if (creada != null && mounted) {
      Navigator.of(context).pop(creada);
    }
  }

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    final altura = MediaQuery.of(context).size.height;

    return Padding(
      padding: EdgeInsets.only(bottom: MediaQuery.of(context).viewInsets.bottom),
      child: SizedBox(
        height: altura * 0.82,
        child: SafeArea(
          child: Column(
            children: [
              const SizedBox(height: 10),
              Container(
                width: 40,
                height: 4,
                decoration: BoxDecoration(
                  color: tema.colorScheme.outlineVariant,
                  borderRadius: BorderRadius.circular(2),
                ),
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
                child: Row(
                  children: [
                    Expanded(
                      child: Text(
                        'Proponer una canción',
                        style: tema.textTheme.titleLarge?.copyWith(
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ),
                    IconButton(
                      tooltip: 'Cerrar',
                      onPressed: () => Navigator.of(context).pop(),
                      icon: const Icon(Icons.close_rounded),
                    ),
                  ],
                ),
              ),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 20),
                child: TextField(
                  controller: _texto,
                  autofocus: false,
                  onChanged: _alCambiar,
                  textInputAction: TextInputAction.search,
                  onSubmitted: _buscar,
                  decoration: InputDecoration(
                    hintText: 'Busca por título o artista',
                    prefixIcon: const Icon(Icons.search_rounded),
                    suffixIcon: _texto.text.isEmpty
                        ? null
                        : IconButton(
                            onPressed: () {
                              _texto.clear();
                              _buscar('');
                            },
                            icon: const Icon(Icons.clear_rounded),
                          ),
                  ),
                ),
              ),
              const SizedBox(height: 8),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 20),
                child: OutlinedButton.icon(
                  onPressed: _agregarCancion,
                  icon: const Icon(Icons.library_add_rounded),
                  label: const Text('Agregar una canción nueva'),
                  style: OutlinedButton.styleFrom(
                    minimumSize: const Size.fromHeight(44),
                  ),
                ),
              ),
              const SizedBox(height: 8),
              if (_buscando) const LinearProgressIndicator(minHeight: 2),
              if (_error != null)
                Padding(
                  padding: const EdgeInsets.all(16),
                  child: Text(
                    _error!,
                    style: TextStyle(color: tema.colorScheme.error),
                  ),
                ),
              Expanded(
                child: _resultados.isEmpty && !_buscando
                    ? Center(
                        child: Text(
                          _texto.text.isEmpty
                              ? 'Escribe para buscar una canción.'
                              : 'No encontramos canciones con ese texto.',
                          style: tema.textTheme.bodyMedium?.copyWith(
                            color: tema.colorScheme.onSurfaceVariant,
                          ),
                        ),
                      )
                    : ListView.builder(
                        padding: const EdgeInsets.fromLTRB(12, 0, 12, 12),
                        itemCount: _resultados.length,
                        itemBuilder: (context, indice) {
                          final cancion = _resultados[indice];
                          return ListTile(
                            leading: CircleAvatar(
                              backgroundColor: tema.colorScheme.primaryContainer,
                              child: Icon(
                                Icons.music_note_rounded,
                                color: tema.colorScheme.onPrimaryContainer,
                              ),
                            ),
                            title: Text(cancion.titulo),
                            subtitle: Text(
                              [
                                cancion.artista,
                                if (cancion.version.isNotEmpty) cancion.version,
                                if (cancion.genero.isNotEmpty) cancion.genero,
                              ].join(' · '),
                            ),
                            trailing: FilledButton.tonal(
                              onPressed: () =>
                                  Navigator.of(context).pop(cancion.idCancion),
                              child: const Text('Elegir'),
                            ),
                          );
                        },
                      ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

Future<int?> elegirCancion(BuildContext context, PropuestaService servicio) {
  return showModalBottomSheet<int>(
    context: context,
    isScrollControlled: true,
    useSafeArea: true,
    backgroundColor: Theme.of(context).colorScheme.surface,
    builder: (context) => BuscarCancionSheet(servicio: servicio),
  );
}
