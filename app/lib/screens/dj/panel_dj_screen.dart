import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../../core/api_exception.dart';
import '../../models/catalogo_models.dart';
import '../../services/catalogo_service.dart';
import '../../services/sesion_service.dart';
import '../../state/auth_state.dart';
import '../../state/catalogo_state.dart';
import '../../widgets/chip_estado.dart';
import '../../widgets/dialogos.dart';
import '../../widgets/marca_clubbeat.dart';

class PanelDjScreen extends StatefulWidget {
  const PanelDjScreen({super.key, required this.idDiscoteca});

  final int idDiscoteca;

  @override
  State<PanelDjScreen> createState() => _PanelDjScreenState();
}

class _PanelDjScreenState extends State<PanelDjScreen> {
  late final CatalogoState _catalogo;

  @override
  void initState() {
    super.initState();
    _catalogo = CatalogoState(
      context.read<CatalogoService>(),
      context.read<SesionService>(),
    );
    _cargar();
  }

  Future<void> _cargar() async {
    if (_catalogo.discotecas.isEmpty) {
      await _catalogo.cargarDiscotecas();
    }
    await _catalogo.cargarDiscoteca(widget.idDiscoteca);
  }

  Future<void> _crearSesion(Sala sala) async {
    var titulo = 'Sesión ${_fechaCorta(DateTime.now())}';
    final formulario = GlobalKey<FormState>();
    final confirmado = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text('Nueva sesión en ${sala.nombre}'),
        content: Form(
          key: formulario,
          child: TextFormField(
            initialValue: titulo,
            autofocus: true,
            maxLength: 150,
            textCapitalization: TextCapitalization.sentences,
            onChanged: (valor) => titulo = valor,
            validator: (valor) => (valor ?? '').trim().isEmpty
                ? 'Escribe un nombre para la sesión.'
                : null,
            decoration: const InputDecoration(labelText: 'Nombre de la sesión'),
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(context).pop(false),
            child: const Text('Cancelar'),
          ),
          FilledButton(
            onPressed: () {
              if (formulario.currentState?.validate() ?? false) {
                Navigator.of(context).pop(true);
              }
            },
            child: const Text('Crear y abrir'),
          ),
        ],
      ),
    );
    if (confirmado != true || !mounted) return;
    titulo = titulo.trim();

    try {
      final idSesion = await context.read<SesionService>().crear(
            sala.idSala,
            titulo,
          );
      if (!mounted) return;
      final codigo = await context.read<SesionService>().abrir(idSesion);
      if (!mounted) return;
      await mostrarCodigo(context, codigo, titulo: 'Sesión abierta');
      if (!mounted) return;
      await _catalogo.cargarDiscoteca(widget.idDiscoteca, silencioso: true);
      if (!mounted) return;
      await context.push('/dj/sesion/$idSesion');
      if (!mounted) return;
      await _cargar();
    } on ApiException catch (excepcion) {
      if (!mounted) return;
      mostrarSnack(context, excepcion.mensaje, error: true);
    }
  }

  Future<void> _abrirSesion(SesionResumen sesion) async {
    try {
      final codigo = await context.read<SesionService>().abrir(sesion.idSesion);
      if (!mounted) return;
      await mostrarCodigo(context, codigo, titulo: 'Sesión abierta');
      if (!mounted) return;
      await _catalogo.cargarDiscoteca(widget.idDiscoteca, silencioso: true);
    } on ApiException catch (excepcion) {
      if (!mounted) return;
      mostrarSnack(context, excepcion.mensaje, error: true);
    }
  }

  Future<void> _accionSesion(
    SesionResumen sesion,
    String accion,
  ) async {
    final servicio = context.read<SesionService>();
    try {
      switch (accion) {
        case 'pausar':
          await servicio.pausar(sesion.idSesion);
        case 'reanudar':
          await servicio.reanudar(sesion.idSesion);
        case 'cerrar':
          final confirmado = await confirmar(
            context,
            titulo: 'Cerrar sesión',
            mensaje:
                'Se cerrarán la votación, la cola, el desempate y las participaciones de «${sesion.nombre}».',
            etiqueta: 'Cerrar sesión',
            destructivo: true,
          );
          if (!confirmado) return;
          await servicio.cerrar(sesion.idSesion);
        case 'cancelar':
          final confirmado = await confirmar(
            context,
            titulo: 'Cancelar sesión',
            mensaje: 'La sesión programada se cancelará y no podrá abrirse.',
            etiqueta: 'Cancelar sesión',
            destructivo: true,
          );
          if (!confirmado || !mounted) return;
          await servicio.cancelar(sesion.idSesion);
      }
      if (!mounted) return;
      await _catalogo.cargarDiscoteca(widget.idDiscoteca, silencioso: true);
    } on ApiException catch (excepcion) {
      if (!mounted) return;
      mostrarSnack(context, excepcion.mensaje, error: true);
    }
  }

  Future<void> _regenerarCodigo(SesionResumen sesion) async {
    try {
      final codigo =
          await context.read<SesionService>().regenerarCodigo(sesion.idSesion);
      if (!mounted) return;
      await mostrarCodigo(context, codigo, titulo: 'Nuevo código');
    } on ApiException catch (excepcion) {
      if (!mounted) return;
      mostrarSnack(context, excepcion.mensaje, error: true);
    }
  }

  Future<void> _abrirPanelSesion(SesionResumen sesion) async {
    await context.push('/dj/sesion/${sesion.idSesion}');
    if (!mounted) return;
    await _cargar();
  }

  @override
  void dispose() {
    _catalogo.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return ChangeNotifierProvider<CatalogoState>.value(
      value: _catalogo,
      child: Consumer<CatalogoState>(
        builder: (context, estado, _) {
          final tema = Theme.of(context);
          final usuario = context.watch<AuthState>().usuario;
          final esDj = usuario?.membresias.any(
                (m) => m.esDj && m.idDiscoteca == widget.idDiscoteca,
              ) ??
              false;
          final discoteca = estado.discotecaActual;
          final sesionesProgramadas = estado.sesiones
              .where((s) => s.estado == 'PROGRAMADA')
              .toList(growable: false);
          final sesionesAbiertas =
              estado.sesiones.where((s) => s.abierta).toList(growable: false);
          final sesionesCerradas = estado.sesiones
              .where((s) => s.estado == 'FINALIZADA' || s.estado == 'CANCELADA')
              .toList(growable: false);
          final correo = usuario?.correo.toLowerCase() ?? '';
          final salasPropias = estado.djSalas
              .where((dj) => (dj.correoDj ?? '').toLowerCase() == correo)
              .map((dj) => dj.idSala)
              .toSet();

          return Scaffold(
            appBar: AppBar(
              title: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Panel de DJ',
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w500),
                  ),
                  Text(
                    discoteca?.nombre ?? 'Cargando…',
                    style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w700),
                  ),
                ],
              ),
              actions: [
                Padding(
                  padding: const EdgeInsets.only(right: 8),
                  child: IconButton(
                    tooltip: 'Actualizar',
                    onPressed: _cargar,
                    icon: const Icon(Icons.refresh_rounded),
                  ),
                ),
              ],
            ),
            body: RefreshIndicator(
              onRefresh: _cargar,
              child: ListView(
                padding: const EdgeInsets.fromLTRB(16, 8, 16, 28),
                children: [
                  if (estado.error != null)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 12),
                      child: Text(
                        estado.error!,
                        style: TextStyle(color: tema.colorScheme.error),
                      ),
                    ),
                  Row(
                    children: [
                      const MarcaClubBeat(compacta: true),
                      const Spacer(),
                      if (esDj)
                        ChipEstado(
                          estado: sesionesAbiertas.isEmpty ? 'PROGRAMADA' : 'ACTIVA',
                        )
                      else
                        const Chip(label: Text('Solo lectura')),
                    ],
                  ),
                  const SizedBox(height: 18),
                  Text(
                    'Salas',
                    style: tema.textTheme.titleMedium?.copyWith(
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  const SizedBox(height: 8),
                  if (estado.cargando && estado.salas.isEmpty)
                    const Padding(
                      padding: EdgeInsets.all(24),
                      child: Center(child: CircularProgressIndicator()),
                    )
                  else if (estado.salas.isEmpty)
                    const Card(
                      child: Padding(
                        padding: EdgeInsets.all(18),
                        child: Text('No hay salas en esta discoteca.'),
                      ),
                    )
                  else
                    ...estado.salas.map(
                      (sala) => _TarjetaSala(
                        sala: sala,
                        onCrear: esDj &&
                                sala.activa &&
                                !sala.ocupada &&
                                salasPropias.contains(sala.idSala)
                            ? () => _crearSesion(sala)
                            : null,
                        sinDj: esDj && !salasPropias.contains(sala.idSala),
                      ),
                    ),
                  if (sesionesProgramadas.isNotEmpty) ...[
                    const SizedBox(height: 18),
                    Text(
                      'Sesiones programadas',
                      style: tema.textTheme.titleMedium?.copyWith(
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    const SizedBox(height: 8),
                    ...sesionesProgramadas.map(
                      (sesion) => _TarjetaSesionDj(
                        sesion: sesion,
                        onAbrir: esDj ? () => _abrirSesion(sesion) : null,
                        onPanel: null,
                        onPausar: null,
                        onReanudar: null,
                        onCerrar: esDj
                            ? () => _accionSesion(sesion, 'cancelar')
                            : null,
                        onCodigo: null,
                      ),
                    ),
                  ],
                  const SizedBox(height: 18),
                  Text(
                    'Sesiones en curso',
                    style: tema.textTheme.titleMedium?.copyWith(
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  const SizedBox(height: 8),
                  if (sesionesAbiertas.isEmpty)
                    Card(
                      child: Padding(
                        padding: const EdgeInsets.all(18),
                        child: Text(
                          'No hay sesiones activas. Crea una desde una sala libre.',
                          style: tema.textTheme.bodyMedium?.copyWith(
                            color: tema.colorScheme.onSurfaceVariant,
                          ),
                        ),
                      ),
                    )
                  else
                    ...sesionesAbiertas.map(
                      (sesion) => _TarjetaSesionDj(
                        sesion: sesion,
                        onAbrir: null,
                        onPanel: () => _abrirPanelSesion(sesion),
                        onPausar: esDj && sesion.estado == 'ACTIVA'
                            ? () => _accionSesion(sesion, 'pausar')
                            : null,
                        onReanudar: esDj && sesion.estado == 'PAUSADA'
                            ? () => _accionSesion(sesion, 'reanudar')
                            : null,
                        onCerrar: esDj
                            ? () => _accionSesion(sesion, 'cerrar')
                            : null,
                        onCodigo: esDj &&
                                (sesion.estado == 'ACTIVA' ||
                                    sesion.estado == 'PAUSADA')
                            ? () => _regenerarCodigo(sesion)
                            : null,
                      ),
                    ),
                  if (sesionesCerradas.isNotEmpty) ...[
                    const SizedBox(height: 18),
                    Text(
                      'Historial reciente',
                      style: tema.textTheme.titleMedium?.copyWith(
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    const SizedBox(height: 8),
                    ...sesionesCerradas.take(8).map(
                          (sesion) => _TarjetaSesionDj(
                            sesion: sesion,
                            onAbrir: null,
                            onPanel: null,
                            onPausar: null,
                            onReanudar: null,
                            onCerrar: null,
                            onCodigo: null,
                          ),
                        ),
                  ],
                ],
              ),
            ),
          );
        },
      ),
    );
  }

  static String _fechaCorta(DateTime fecha) {
    final dia = fecha.day.toString().padLeft(2, '0');
    final mes = fecha.month.toString().padLeft(2, '0');
    final hora = fecha.hour.toString().padLeft(2, '0');
    final minuto = fecha.minute.toString().padLeft(2, '0');
    return '$dia/$mes $hora:$minuto';
  }
}

class _TarjetaSala extends StatelessWidget {
  const _TarjetaSala({
    required this.sala,
    this.onCrear,
    this.sinDj = false,
  });

  final Sala sala;
  final VoidCallback? onCrear;
  final bool sinDj;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Card(
      child: Padding(
        padding: const EdgeInsets.fromLTRB(16, 12, 12, 12),
        child: Row(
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
                    sala.activa
                        ? sala.ocupada
                            ? 'Ocupada por una sesión en curso'
                            : 'Libre para abrir una sesión'
                        : 'Sala inactiva',
                    style: tema.textTheme.bodySmall?.copyWith(
                      color: tema.colorScheme.onSurfaceVariant,
                    ),
                  ),
                ],
              ),
            ),
            if (sala.ocupada)
              const Padding(
                padding: EdgeInsets.symmetric(horizontal: 6),
                child: ChipEstado(estado: 'ACTIVA'),
              )
            else if (onCrear != null)
              FilledButton.tonal(
                onPressed: onCrear,
                child: const Text('Abrir sesión'),
              )
            else if (sinDj)
              const Padding(
                padding: EdgeInsets.symmetric(horizontal: 6),
                child: Chip(label: Text('Sin DJ')),
              ),
          ],
        ),
      ),
    );
  }
}

class _TarjetaSesionDj extends StatelessWidget {
  const _TarjetaSesionDj({
    required this.sesion,
    this.onAbrir,
    this.onPanel,
    this.onPausar,
    this.onReanudar,
    this.onCerrar,
    this.onCodigo,
  });

  final SesionResumen sesion;
  final VoidCallback? onAbrir;
  final VoidCallback? onPanel;
  final VoidCallback? onPausar;
  final VoidCallback? onReanudar;
  final VoidCallback? onCerrar;
  final VoidCallback? onCodigo;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    final sinAcciones = onAbrir == null &&
        onPanel == null &&
        onPausar == null &&
        onReanudar == null &&
        onCerrar == null &&
        onCodigo == null;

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
            if (!sinAcciones) ...[
              const SizedBox(height: 10),
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: [
                  if (onAbrir != null)
                    FilledButton.tonalIcon(
                      onPressed: onAbrir,
                      icon: const Icon(Icons.play_arrow_rounded, size: 18),
                      label: const Text('Abrir'),
                    ),
                  if (onPanel != null)
                    FilledButton.icon(
                      onPressed: onPanel,
                      icon: const Icon(Icons.dashboard_rounded, size: 18),
                      label: const Text('Abrir panel'),
                    ),
                  if (onCodigo != null)
                    OutlinedButton.icon(
                      onPressed: onCodigo,
                      icon: const Icon(Icons.key_rounded, size: 18),
                      label: const Text('Código'),
                    ),
                  if (onPausar != null)
                    OutlinedButton.icon(
                      onPressed: onPausar,
                      icon: const Icon(Icons.pause_rounded, size: 18),
                      label: const Text('Pausar'),
                    ),
                  if (onReanudar != null)
                    OutlinedButton.icon(
                      onPressed: onReanudar,
                      icon: const Icon(Icons.play_arrow_rounded, size: 18),
                      label: const Text('Reanudar'),
                    ),
                  if (onCerrar != null)
                    OutlinedButton.icon(
                      onPressed: onCerrar,
                      icon: const Icon(Icons.stop_circle_outlined, size: 18),
                      label: const Text('Cerrar'),
                    ),
                ],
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
