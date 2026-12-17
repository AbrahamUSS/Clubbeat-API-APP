import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../../core/validators.dart';
import '../../models/catalogo_models.dart';
import '../../services/catalogo_service.dart';
import '../../services/sesion_service.dart';
import '../../state/auth_state.dart';
import '../../state/catalogo_state.dart';
import '../../widgets/chip_estado.dart';
import '../../widgets/dialogos.dart';
import '../../widgets/marca_clubbeat.dart';

/// Administración de discotecas: salas, membresías, DJ por sala y sesiones
/// abandonadas. El backend vuelve a validar todos los permisos.
class PanelAdminScreen extends StatefulWidget {
  const PanelAdminScreen({super.key});

  @override
  State<PanelAdminScreen> createState() => _PanelAdminScreenState();
}

class _PanelAdminScreenState extends State<PanelAdminScreen> {
  late final CatalogoState _catalogo;
  final _correoMiembro = TextEditingController();
  final _nombreSala = TextEditingController();
  final _descripcionSala = TextEditingController();
  final Set<int> _salasSeleccionadas = <int>{};

  String _rol = 'DJ';
  bool _cargandoInicial = true;
  bool _puedeAdministrar = false;

  @override
  void initState() {
    super.initState();
    _catalogo = CatalogoState(
      context.read<CatalogoService>(),
      context.read<SesionService>(),
    );
    final usuario = context.read<AuthState>().usuario;
    _puedeAdministrar = usuario?.esAdministradorGeneral == true ||
        usuario?.esAdministradorDeAlguna == true;
    if (_puedeAdministrar) {
      _cargar();
    } else {
      _cargandoInicial = false;
    }
  }

  Future<void> _cargar() async {
    await _catalogo.cargarDiscotecas();
    if (!mounted) return;
    if (_catalogo.discotecas.isNotEmpty) {
      final actual = _catalogo.idDiscoteca;
      final sigueVisible = actual != null &&
          _catalogo.discotecas.any((d) => d.idDiscoteca == actual);
      if (actual != null && sigueVisible) {
        await _catalogo.cargarDiscoteca(actual);
      } else {
        await _catalogo.cargarDiscoteca(_catalogo.discotecas.first.idDiscoteca);
      }
    }
    if (mounted) setState(() => _cargandoInicial = false);
  }

  Future<void> _seleccionarDiscoteca(int idDiscoteca) async {
    _salasSeleccionadas.clear();
    setState(() {});
    await _catalogo.cargarDiscoteca(idDiscoteca);
  }

  Future<void> _crearSala() async {
    final nombre = _nombreSala.text.trim();
    final descripcion = _descripcionSala.text.trim();
    if (nombre.isEmpty) {
      mostrarSnack(context, 'Escribe el nombre de la sala.', error: true);
      return;
    }
    if (nombre.length > 100) {
      mostrarSnack(
        context,
        'El nombre de la sala no puede superar 100 caracteres.',
        error: true,
      );
      return;
    }
    if (descripcion.length > 500) {
      mostrarSnack(
        context,
        'La descripción no puede superar 500 caracteres.',
        error: true,
      );
      return;
    }
    final error = await _catalogo.crearSala(nombre, descripcion);
    if (!mounted) return;
    if (error != null) {
      mostrarSnack(context, error, error: true);
      return;
    }
    _nombreSala.clear();
    _descripcionSala.clear();
    mostrarSnack(context, 'Sala creada.');
  }

  Future<void> _asignarMiembro() async {
    final correo = _correoMiembro.text.trim();
    final errorCorreo = Validators.correo(correo);
    if (errorCorreo != null) {
      mostrarSnack(context, errorCorreo, error: true);
      return;
    }
    if (_rol == 'DJ' && _salasSeleccionadas.isEmpty) {
      mostrarSnack(
        context,
        'Selecciona al menos una sala para el DJ.',
        error: true,
      );
      return;
    }
    final error = await _catalogo.asignarMiembro(
      correo,
      _rol,
      _rol == 'DJ' ? _salasSeleccionadas.toList() : const [],
    );
    if (!mounted) return;
    if (error != null) {
      mostrarSnack(context, error, error: true);
      return;
    }
    _correoMiembro.clear();
    _salasSeleccionadas.clear();
    setState(() {});
    mostrarSnack(
      context,
      _rol == 'DJ'
          ? 'DJ asignado a las salas seleccionadas.'
          : 'Administrador de discoteca asignado.',
    );
  }

  Future<void> _asignarDjASala(Sala sala) async {
    var correo = _djDeSala(sala.idSala)?.correoDj ?? '';
    final formulario = GlobalKey<FormState>();
    final confirmado = await showDialog<String>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text('DJ de ${sala.nombre}'),
        content: Form(
          key: formulario,
          child: TextFormField(
            initialValue: correo,
            autofocus: true,
            keyboardType: TextInputType.emailAddress,
            onChanged: (valor) => correo = valor,
            validator: Validators.correo,
            decoration: const InputDecoration(
              labelText: 'Correo del DJ',
              hintText: 'dj@clubbeat.local',
            ),
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(context).pop(),
            child: const Text('Cancelar'),
          ),
          FilledButton(
            onPressed: () {
              if (formulario.currentState?.validate() ?? false) {
                Navigator.of(context).pop(correo.trim());
              }
            },
            child: const Text('Asignar'),
          ),
        ],
      ),
    );
    if (confirmado == null || !mounted) return;
    final error = await _catalogo.asignarDj(sala.idSala, confirmado);
    if (!mounted) return;
    if (error != null) {
      mostrarSnack(context, error, error: true);
      return;
    }
    mostrarSnack(context, 'DJ asignado a ${sala.nombre}.');
  }

  Future<void> _quitarDj(Sala sala) async {
    final confirmado = await confirmar(
      context,
      titulo: 'Quitar DJ de ${sala.nombre}',
      mensaje:
          'La sala quedará sin DJ responsable. Las sesiones futuras deberán asignarse de nuevo.',
      etiqueta: 'Quitar DJ',
      destructivo: true,
    );
    if (!confirmado || !mounted) return;
    final error = await _catalogo.desasignarDj(sala.idSala);
    if (!mounted) return;
    if (error != null) {
      mostrarSnack(context, error, error: true);
      return;
    }
    mostrarSnack(context, 'DJ quitado de ${sala.nombre}.');
  }

  Future<void> _eliminarSala(Sala sala) async {
    final confirmado = await confirmar(
      context,
      titulo: 'Eliminar sala ${sala.nombre}',
      mensaje:
          'Se desactivará la sala. No se puede si tiene sesiones en curso.',
      etiqueta: 'Eliminar',
      destructivo: true,
    );
    if (!confirmado || !mounted) return;
    final error = await _catalogo.eliminarSala(sala.idSala);
    if (!mounted) return;
    if (error != null) {
      mostrarSnack(context, error, error: true);
      return;
    }
    mostrarSnack(context, 'Sala eliminada.');
  }

  Future<void> _liberarSesion(SesionResumen sesion) async {
    final confirmado = await confirmar(
      context,
      titulo: 'Liberar sesión',
      mensaje:
          'Se cerrarán los datos abiertos de «${sesion.nombre}» y la sala quedará libre. La sesión pasará a cancelada.',
      etiqueta: 'Liberar',
      destructivo: true,
    );
    if (!confirmado || !mounted) return;
    final error = await _catalogo.liberarSesion(sesion.idSesion);
    if (!mounted) return;
    if (error != null) {
      mostrarSnack(context, error, error: true);
      return;
    }
    mostrarSnack(context, 'Sesión liberada.');
  }

  DjSala? _djDeSala(int idSala) {
    for (final asignacion in _catalogo.djSalas) {
      if (asignacion.idSala == idSala) return asignacion;
    }
    return null;
  }

  @override
  void dispose() {
    _correoMiembro.dispose();
    _nombreSala.dispose();
    _descripcionSala.dispose();
    _catalogo.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);

    if (!_puedeAdministrar) {
      return Scaffold(
        appBar: AppBar(title: const Text('Administración')),
        body: const Center(
          child: Padding(
            padding: EdgeInsets.all(32),
            child: Text(
              'Solo la administración de una discoteca puede entrar a este panel.',
              textAlign: TextAlign.center,
            ),
          ),
        ),
      );
    }

    return ChangeNotifierProvider<CatalogoState>.value(
      value: _catalogo,
      child: Consumer<CatalogoState>(
        builder: (context, estado, _) {
          final discoteca = estado.discotecaActual;
          final salasActivas = estado.salas.where((s) => s.activa).toList();
          final sesiones = [...estado.sesiones]
            ..sort((a, b) => b.idSesion.compareTo(a.idSesion));

          return Scaffold(
            appBar: AppBar(
              title: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Administración',
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w500),
                  ),
                  Text(
                    discoteca?.nombre ?? 'Discotecas',
                    style: const TextStyle(
                      fontSize: 17,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                ],
              ),
              actions: [
                IconButton(
                  tooltip: 'Actualizar',
                  onPressed: _cargar,
                  icon: const Icon(Icons.refresh_rounded),
                ),
                const SizedBox(width: 4),
              ],
            ),
            body: _cargandoInicial
                ? const Center(child: CircularProgressIndicator())
                : RefreshIndicator(
                    onRefresh: _cargar,
                    child: ListView(
                      padding: const EdgeInsets.fromLTRB(16, 8, 16, 28),
                      children: [
                        const MarcaClubBeat(compacta: true),
                        const SizedBox(height: 14),
                        if (estado.error != null) ...[
                          _MensajeError(mensaje: estado.error!),
                          const SizedBox(height: 10),
                        ],
                        _SelectorDiscoteca(
                          discotecas: estado.discotecas,
                          seleccionada: estado.idDiscoteca,
                          onCambiar: _seleccionarDiscoteca,
                        ),
                        if (estado.discotecas.isEmpty)
                          const Card(
                            child: Padding(
                              padding: EdgeInsets.all(18),
                              child: Text(
                                'No tienes discotecas disponibles para administrar.',
                              ),
                            ),
                          )
                        else if (discoteca != null) ...[
                          const SizedBox(height: 18),
                          _Seccion(
                            titulo: 'Salas',
                            descripcion:
                                'Crea salas y asigna el DJ responsable de cada una.',
                          ),
                          const SizedBox(height: 10),
                          if (estado.salas.isEmpty)
                            const Card(
                              child: Padding(
                                padding: EdgeInsets.all(18),
                                child: Text('Esta discoteca no tiene salas.'),
                              ),
                            )
                          else
                            ...estado.salas.map(
                              (sala) => _TarjetaSalaAdmin(
                                sala: sala,
                                dj: _djDeSala(sala.idSala),
                                onAsignarDj: () => _asignarDjASala(sala),
                                onQuitarDj: () => _quitarDj(sala),
                                onEliminar: () => _eliminarSala(sala),
                              ),
                            ),
                          const SizedBox(height: 12),
                          _FormularioSala(
                            nombre: _nombreSala,
                            descripcion: _descripcionSala,
                            onCrear: _crearSala,
                          ),
                          const SizedBox(height: 24),
                          _Seccion(
                            titulo: 'Membresías',
                            descripcion:
                                'Asigna un DJ (con sus salas) o un administrador de esta discoteca.',
                          ),
                          const SizedBox(height: 10),
                          _FormularioMiembro(
                            correo: _correoMiembro,
                            rol: _rol,
                            salas: salasActivas,
                            seleccionadas: _salasSeleccionadas,
                            onCambiarRol: (rol) {
                              setState(() {
                                _rol = rol;
                                if (rol != 'DJ') _salasSeleccionadas.clear();
                              });
                            },
                            onCambiarSala: (idSala, marcada) {
                              setState(() {
                                if (marcada) {
                                  _salasSeleccionadas.add(idSala);
                                } else {
                                  _salasSeleccionadas.remove(idSala);
                                }
                              });
                            },
                            onAsignar: _asignarMiembro,
                          ),
                          const SizedBox(height: 24),
                          _Seccion(
                            titulo: 'Sesiones',
                            descripcion:
                                'Supervisa las sesiones y libera las que quedaron abandonadas.',
                          ),
                          const SizedBox(height: 10),
                          if (sesiones.isEmpty)
                            const Card(
                              child: Padding(
                                padding: EdgeInsets.all(18),
                                child: Text('No hay sesiones en esta discoteca.'),
                              ),
                            )
                          else
                            ...sesiones.map(
                              (sesion) => _TarjetaSesionAdmin(
                                sesion: sesion,
                                onLiberar: sesion.puedeLiberarse
                                    ? () => _liberarSesion(sesion)
                                    : null,
                              ),
                            ),
                        ],
                        const SizedBox(height: 24),
                        Center(
                          child: Text(
                            'ClubBeat · administración · ${tema.colorScheme.brightness.name}',
                            style: tema.textTheme.bodySmall?.copyWith(
                              color: tema.colorScheme.onSurfaceVariant,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
          );
        },
      ),
    );
  }
}

class _SelectorDiscoteca extends StatelessWidget {
  const _SelectorDiscoteca({
    required this.discotecas,
    required this.seleccionada,
    required this.onCambiar,
  });

  final List<Discoteca> discotecas;
  final int? seleccionada;
  final ValueChanged<int> onCambiar;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    if (discotecas.isEmpty) return const SizedBox.shrink();

    final valor = discotecas.any((d) => d.idDiscoteca == seleccionada)
        ? seleccionada
        : discotecas.first.idDiscoteca;

    return Card(
      child: Padding(
        padding: const EdgeInsets.fromLTRB(14, 6, 10, 6),
        child: Row(
          children: [
            Icon(Icons.apartment_rounded, color: tema.colorScheme.primary),
            const SizedBox(width: 12),
            Expanded(
              child: DropdownButtonHideUnderline(
                child: DropdownButton<int>(
                  value: valor,
                  isExpanded: true,
                  items: discotecas
                      .map(
                        (discoteca) => DropdownMenuItem<int>(
                          value: discoteca.idDiscoteca,
                          child: Text(discoteca.nombre),
                        ),
                      )
                      .toList(growable: false),
                  onChanged: (id) {
                    if (id != null) onCambiar(id);
                  },
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _TarjetaSalaAdmin extends StatelessWidget {
  const _TarjetaSalaAdmin({
    required this.sala,
    required this.dj,
    required this.onAsignarDj,
    required this.onQuitarDj,
    required this.onEliminar,
  });

  final Sala sala;
  final DjSala? dj;
  final VoidCallback onAsignarDj;
  final VoidCallback onQuitarDj;
  final VoidCallback onEliminar;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    final asignada = dj?.asignada == true;

    return Card(
      margin: const EdgeInsets.only(bottom: 10),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(16, 12, 12, 10),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                CircleAvatar(
                  backgroundColor: sala.activa
                      ? tema.colorScheme.primaryContainer
                      : tema.colorScheme.surfaceContainerHighest,
                  child: Icon(
                    Icons.meeting_room_rounded,
                    color: sala.activa
                        ? tema.colorScheme.onPrimaryContainer
                        : tema.colorScheme.outline,
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        sala.nombre,
                        style: tema.textTheme.titleSmall?.copyWith(
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      Text(
                        sala.descripcion.isEmpty
                            ? 'Sin descripción'
                            : sala.descripcion,
                        style: tema.textTheme.bodySmall?.copyWith(
                          color: tema.colorScheme.onSurfaceVariant,
                        ),
                      ),
                    ],
                  ),
                ),
                if (sala.ocupada) const ChipEstado(estado: 'ACTIVA'),
              ],
            ),
            const SizedBox(height: 10),
            Container(
              width: double.infinity,
              padding: const EdgeInsets.all(10),
              decoration: BoxDecoration(
                color: tema.colorScheme.surfaceContainerHighest,
                borderRadius: BorderRadius.circular(12),
              ),
              child: Row(
                children: [
                  Icon(
                    Icons.headphones_rounded,
                    size: 18,
                    color: asignada
                        ? tema.colorScheme.primary
                        : tema.colorScheme.outline,
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Text(
                      asignada
                          ? 'DJ: ${dj!.nombreDj ?? 'sin nombre'} · ${dj!.correoDj ?? ''}'
                          : 'Sin DJ responsable',
                      style: tema.textTheme.bodySmall,
                    ),
                  ),
                  if (asignada)
                    TextButton(
                      onPressed: onQuitarDj,
                      style: TextButton.styleFrom(
                        foregroundColor: tema.colorScheme.error,
                      ),
                      child: const Text('Quitar'),
                    ),
                  TextButton(
                    onPressed: sala.activa ? onAsignarDj : null,
                    child: Text(asignada ? 'Reasignar' : 'Asignar DJ'),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 8),
            Align(
              alignment: Alignment.centerRight,
              child: TextButton.icon(
                onPressed: sala.ocupada ? null : onEliminar,
                style: TextButton.styleFrom(
                  foregroundColor: tema.colorScheme.error,
                ),
                icon: const Icon(Icons.delete_outline_rounded, size: 18),
                label: const Text('Eliminar sala'),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _FormularioSala extends StatelessWidget {
  const _FormularioSala({
    required this.nombre,
    required this.descripcion,
    required this.onCrear,
  });

  final TextEditingController nombre;
  final TextEditingController descripcion;
  final VoidCallback onCrear;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'Nueva sala',
              style: Theme.of(context)
                  .textTheme
                  .titleSmall
                  ?.copyWith(fontWeight: FontWeight.w700),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: nombre,
              maxLength: 100,
              textCapitalization: TextCapitalization.sentences,
              decoration: const InputDecoration(
                labelText: 'Nombre',
                counterText: '',
              ),
            ),
            const SizedBox(height: 8),
            TextField(
              controller: descripcion,
              maxLength: 500,
              maxLines: 2,
              textCapitalization: TextCapitalization.sentences,
              decoration: const InputDecoration(
                labelText: 'Descripción (opcional)',
              ),
            ),
            const SizedBox(height: 8),
            Align(
              alignment: Alignment.centerRight,
              child: FilledButton.icon(
                onPressed: onCrear,
                icon: const Icon(Icons.add_rounded, size: 18),
                label: const Text('Crear sala'),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _FormularioMiembro extends StatelessWidget {
  const _FormularioMiembro({
    required this.correo,
    required this.rol,
    required this.salas,
    required this.seleccionadas,
    required this.onCambiarRol,
    required this.onCambiarSala,
    required this.onAsignar,
  });

  final TextEditingController correo;
  final String rol;
  final List<Sala> salas;
  final Set<int> seleccionadas;
  final ValueChanged<String> onCambiarRol;
  final void Function(int idSala, bool marcada) onCambiarSala;
  final VoidCallback onAsignar;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            TextField(
              controller: correo,
              keyboardType: TextInputType.emailAddress,
              decoration: const InputDecoration(
                labelText: 'Correo del usuario',
                hintText: 'persona@clubbeat.local',
                prefixIcon: Icon(Icons.alternate_email_rounded),
              ),
            ),
            const SizedBox(height: 12),
            SegmentedButton<String>(
              segments: const [
                ButtonSegment<String>(
                  value: 'DJ',
                  label: Text('DJ'),
                  icon: Icon(Icons.headphones_rounded, size: 18),
                ),
                ButtonSegment<String>(
                  value: 'ADMIN_DISCOTECA',
                  label: Text('Administrador'),
                  icon: Icon(Icons.admin_panel_settings_rounded, size: 18),
                ),
              ],
              selected: {rol},
              onSelectionChanged: (seleccion) =>
                  onCambiarRol(seleccion.first),
            ),
            if (rol == 'DJ') ...[
              const SizedBox(height: 12),
              Text(
                'Salas del DJ',
                style: tema.textTheme.labelLarge?.copyWith(
                  fontWeight: FontWeight.w700,
                ),
              ),
              const SizedBox(height: 6),
              if (salas.isEmpty)
                Text(
                  'No hay salas activas. Crea una sala primero.',
                  style: tema.textTheme.bodySmall?.copyWith(
                    color: tema.colorScheme.error,
                  ),
                )
              else
                ExpansionTile(
                  tilePadding: EdgeInsets.zero,
                  title: Text(
                    seleccionadas.isEmpty
                        ? 'Seleccionar salas'
                        : '${seleccionadas.length} sala(s) seleccionada(s)',
                    style: tema.textTheme.bodyMedium,
                  ),
                  children: salas
                      .map(
                        (sala) => CheckboxListTile(
                          dense: true,
                          title: Text(sala.nombre),
                          value: seleccionadas.contains(sala.idSala),
                          onChanged: (marcada) =>
                              onCambiarSala(sala.idSala, marcada == true),
                        ),
                      )
                      .toList(growable: false),
                ),
            ],
            const SizedBox(height: 12),
            Align(
              alignment: Alignment.centerRight,
              child: FilledButton.icon(
                onPressed: onAsignar,
                icon: const Icon(Icons.person_add_alt_1_rounded, size: 18),
                label: const Text('Asignar membresía'),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _TarjetaSesionAdmin extends StatelessWidget {
  const _TarjetaSesionAdmin({required this.sesion, this.onLiberar});

  final SesionResumen sesion;
  final VoidCallback? onLiberar;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Card(
      margin: const EdgeInsets.only(bottom: 10),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(16, 12, 12, 10),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        sesion.nombre,
                        style: tema.textTheme.titleSmall?.copyWith(
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      Text(
                        '${sesion.sala} · ${_fecha(sesion.inicioProgramado)}',
                        style: tema.textTheme.bodySmall?.copyWith(
                          color: tema.colorScheme.onSurfaceVariant,
                        ),
                      ),
                    ],
                  ),
                ),
                ChipEstado(estado: sesion.estado),
              ],
            ),
            if (onLiberar != null) ...[
              const SizedBox(height: 8),
              Align(
                alignment: Alignment.centerRight,
                child: OutlinedButton.icon(
                  onPressed: onLiberar,
                  style: OutlinedButton.styleFrom(
                    foregroundColor: tema.colorScheme.error,
                  ),
                  icon: const Icon(Icons.lock_open_rounded, size: 18),
                  label: const Text('Liberar sesión'),
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }

  static String _fecha(DateTime? valor) {
    if (valor == null) return 'sin fecha';
    final local = valor.toLocal();
    final dia = local.day.toString().padLeft(2, '0');
    final mes = local.month.toString().padLeft(2, '0');
    final hora = local.hour.toString().padLeft(2, '0');
    final minuto = local.minute.toString().padLeft(2, '0');
    return '$dia/$mes $hora:$minuto';
  }
}

class _Seccion extends StatelessWidget {
  const _Seccion({required this.titulo, required this.descripcion});

  final String titulo;
  final String descripcion;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          titulo,
          style: tema.textTheme.titleMedium?.copyWith(
            fontWeight: FontWeight.w700,
          ),
        ),
        const SizedBox(height: 2),
        Text(
          descripcion,
          style: tema.textTheme.bodySmall?.copyWith(
            color: tema.colorScheme.onSurfaceVariant,
          ),
        ),
      ],
    );
  }
}

class _MensajeError extends StatelessWidget {
  const _MensajeError({required this.mensaje});

  final String mensaje;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Container(
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: tema.colorScheme.errorContainer,
        borderRadius: BorderRadius.circular(12),
      ),
      child: Text(
        mensaje,
        style: TextStyle(color: tema.colorScheme.onErrorContainer),
      ),
    );
  }
}
