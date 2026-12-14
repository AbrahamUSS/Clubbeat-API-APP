import 'dart:async';

import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../../models/propuesta_models.dart';
import '../../models/sesion_models.dart';
import '../../services/desempate_service.dart';
import '../../services/propuesta_service.dart';
import '../../services/realtime_service.dart';
import '../../services/sesion_service.dart';
import '../../state/auth_state.dart';
import '../../state/desempate_state.dart';
import '../../state/propuesta_state.dart';
import '../../state/sesion_state.dart';
import '../../widgets/buscar_cancion_sheet.dart';
import '../../widgets/chip_estado.dart';
import '../../widgets/dialogos.dart';
import '../../widgets/tarjeta_desempate.dart';
import '../../widgets/tarjeta_propuesta.dart';

class SesionAsistenteScreen extends StatefulWidget {
  const SesionAsistenteScreen({super.key, required this.idSesion});

  final int idSesion;

  @override
  State<SesionAsistenteScreen> createState() => _SesionAsistenteScreenState();
}

class _SesionAsistenteScreenState extends State<SesionAsistenteScreen> {
  late final SesionState _sesion;
  late final PropuestaState _propuestas;
  late final DesempateState _desempates;
  SesionRealtime? _realtime;
  StreamSubscription<dynamic>? _eventos;
  StreamSubscription<void>? _polling;
  bool _refrescando = false;
  int _filtro = 0;

  @override
  void initState() {
    super.initState();
    _sesion = SesionState(context.read<SesionService>());
    _propuestas = PropuestaState(context.read<PropuestaService>());
    _desempates = DesempateState(context.read<DesempateService>());
    _sesion.cargar(widget.idSesion);
    _propuestas.cargar(widget.idSesion);
    _desempates.cargar(widget.idSesion);
    _conectarTiempoReal();
    _polling = refrescarCada(const Duration(seconds: 8)).listen((_) => _refrescar());
  }

  void _conectarTiempoReal() {
    final token = context.read<AuthState>().token;
    if (token == null || token.isEmpty) return;
    _realtime = SesionRealtime(idSesion: widget.idSesion, token: token);
    _eventos = _realtime!.eventos.listen((_) => _refrescar());
    _realtime!.conectar();
  }

  Future<void> _refrescar() async {
    if (_refrescando) return;
    _refrescando = true;
    try {
      await Future.wait([
        _sesion.refrescar(),
        _propuestas.refrescar(),
        _desempates.refrescar(),
      ]);
    } finally {
      _refrescando = false;
    }
    if (!mounted || !_sesion.sinAcceso) return;
    _polling?.cancel();
    _realtime?.desconectar();
  }

  Future<void> _proponer() async {
    final servicio = context.read<PropuestaService>();
    final idCancion = await elegirCancion(context, servicio);
    if (idCancion == null || !mounted) return;
    final error = await _propuestas.proponer(idCancion);
    if (!mounted) return;
    if (error == null) {
      mostrarSnack(context, 'Propuesta enviada. El DJ la revisará.');
    } else {
      mostrarSnack(context, error, error: true);
    }
  }

  Future<void> _votar(int idPropuesta) async {
    final error = await _propuestas.votar(idPropuesta);
    if (!mounted) return;
    if (error != null) mostrarSnack(context, error, error: true);
  }

  Future<void> _votarDesempate(int idPropuesta) async {
    final error = await _desempates.votar(idPropuesta);
    if (!mounted) return;
    if (error != null) mostrarSnack(context, error, error: true);
  }

  Future<void> _salir() async {
    final confirmado = await confirmar(
      context,
      titulo: 'Salir de la sesión',
      mensaje: 'Dejarás de participar y no podrás proponer ni votar hasta volver a ingresar con el código.',
      etiqueta: 'Salir',
      destructivo: true,
    );
    if (!confirmado || !mounted) return;
    final error = await _sesion.salir();
    if (!mounted) return;
    if (error != null) {
      mostrarSnack(context, error, error: true);
      return;
    }
    context.pop();
  }

  @override
  void dispose() {
    _eventos?.cancel();
    _polling?.cancel();
    _realtime?.desconectar();
    _sesion.dispose();
    _propuestas.dispose();
    _desempates.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return MultiProvider(
      providers: [
        ChangeNotifierProvider<SesionState>.value(value: _sesion),
        ChangeNotifierProvider<PropuestaState>.value(value: _propuestas),
        ChangeNotifierProvider<DesempateState>.value(value: _desempates),
      ],
      child: Consumer3<SesionState, PropuestaState, DesempateState>(
        builder: (context, sesionEstado, propuestasEstado, desempateEstado, _) {
          final sesion = sesionEstado.sesion;
          return Scaffold(
            appBar: AppBar(
              title: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Sesión en vivo',
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w500),
                  ),
                  Text(
                    sesion?.nombre ?? 'Cargando…',
                    style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w700),
                  ),
                ],
              ),
              actions: [
                IconButton(
                  tooltip: 'Actualizar',
                  onPressed: _refrescar,
                  icon: const Icon(Icons.refresh_rounded),
                ),
                PopupMenuButton<String>(
                  onSelected: (valor) {
                    if (valor == 'salir') _salir();
                  },
                  itemBuilder: (context) => const [
                    PopupMenuItem(
                      value: 'salir',
                      child: Row(
                        children: [
                          Icon(Icons.logout_rounded),
                          SizedBox(width: 10),
                          Text('Salir de la sesión'),
                        ],
                      ),
                    ),
                  ],
                ),
              ],
            ),
            floatingActionButton: sesion != null &&
                    sesion.abierta &&
                    !sesionEstado.sinAcceso
                ? FloatingActionButton.extended(
                    onPressed: _proponer,
                    icon: const Icon(Icons.add_rounded),
                    label: const Text('Proponer'),
                  )
                : null,
            body: RefreshIndicator(
              onRefresh: _refrescar,
              child: ListView(
                padding: const EdgeInsets.fromLTRB(16, 8, 16, 96),
                children: [
                  if (sesionEstado.error != null && !sesionEstado.sinAcceso)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 12),
                      child: Text(
                        sesionEstado.error!,
                        style: TextStyle(color: Theme.of(context).colorScheme.error),
                      ),
                    ),
                  if (sesionEstado.sinAcceso)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 12),
                      child: _AvisoSinAcceso(
                        onVolver: () => context.go('/inicio'),
                      ),
                    ),
                  if (!sesionEstado.sinAcceso) ...[
                    if (sesion != null) _CabeceraSesion(sesion: sesion),
                    const SizedBox(height: 14),
                    if (sesion != null && !sesion.abierta)
                      _AvisoSesionCerrada(sesion: sesion),
                    if (desempateEstado.hayRonda) ...[
                      TarjetaDesempate(
                        estado: desempateEstado,
                        esDj: false,
                        onVotar: _votarDesempate,
                      ),
                      const SizedBox(height: 14),
                    ],
                    _Filtros(
                      seleccionado: _filtro,
                      onCambiar: (valor) => setState(() => _filtro = valor),
                      total: propuestasEstado.propuestas.length,
                    ),
                    const SizedBox(height: 10),
                    if (propuestasEstado.cargando &&
                        !propuestasEstado.hayPropuestas)
                      const Padding(
                        padding: EdgeInsets.all(32),
                        child: Center(child: CircularProgressIndicator()),
                      )
                    else if (!propuestasEstado.hayPropuestas)
                      _SinPropuestas(
                        onProponer: sesion?.abierta == true ? _proponer : null,
                      )
                    else
                      ..._filtrar(propuestasEstado.propuestas).map(
                        (propuesta) => TarjetaPropuesta(
                          propuesta: propuesta,
                          miVoto: propuestasEstado.ranking.misVotos.contains(
                            propuesta.idPropuesta,
                          ),
                          onVotar: propuesta.puedeVotarse && sesionEstado.participo
                              ? () => _votar(propuesta.idPropuesta)
                              : null,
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

  List<Propuesta> _filtrar(List<Propuesta> propuestas) {
    return switch (_filtro) {
      1 => propuestas.where((p) => p.aprobada).toList(growable: false),
      2 => propuestas.where((p) => p.enCola || p.sonando).toList(growable: false),
      3 => propuestas.where((p) => p.pendiente || p.pospuesta).toList(growable: false),
      _ => propuestas,
    };
  }
}

class _CabeceraSesion extends StatelessWidget {
  const _CabeceraSesion({required this.sesion});

  final SesionDetalle sesion;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Container(
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(
        gradient: LinearGradient(
          colors: [
            tema.colorScheme.primary.withValues(alpha: 0.85),
            tema.colorScheme.secondary.withValues(alpha: 0.65),
          ],
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
        ),
        borderRadius: BorderRadius.circular(22),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  sesion.nombre,
                  style: tema.textTheme.titleLarge?.copyWith(
                    color: Colors.white,
                    fontWeight: FontWeight.w800,
                  ),
                ),
              ),
              ChipEstado(estado: sesion.estado),
            ],
          ),
          const SizedBox(height: 4),
          Text(
            '${sesion.discoteca} · ${sesion.sala}',
            style: tema.textTheme.bodySmall?.copyWith(
              color: Colors.white.withValues(alpha: 0.85),
            ),
          ),
          const SizedBox(height: 14),
          Row(
            children: [
              _Dato(icono: Icons.groups_rounded, valor: '${sesion.participantesActivos}', texto: 'asistentes'),
              const SizedBox(width: 18),
              _Dato(icono: Icons.library_music_rounded, valor: '${sesion.propuestasAbiertas}', texto: 'propuestas'),
              const SizedBox(width: 18),
              _Dato(icono: Icons.queue_music_rounded, valor: '${sesion.enCola}', texto: 'en cola'),
            ],
          ),
        ],
      ),
    );
  }
}

class _Dato extends StatelessWidget {
  const _Dato({required this.icono, required this.valor, required this.texto});

  final IconData icono;
  final String valor;
  final String texto;

  @override
  Widget build(BuildContext context) {
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Icon(icono, size: 17, color: Colors.white.withValues(alpha: 0.85)),
        const SizedBox(width: 5),
        Text(
          valor,
          style: const TextStyle(
            color: Colors.white,
            fontWeight: FontWeight.w800,
          ),
        ),
        const SizedBox(width: 4),
        Text(
          texto,
          style: TextStyle(
            color: Colors.white.withValues(alpha: 0.85),
            fontSize: 12,
          ),
        ),
      ],
    );
  }
}

class _AvisoSinAcceso extends StatelessWidget {
  const _AvisoSinAcceso({required this.onVolver});

  final VoidCallback onVolver;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Icon(Icons.lock_clock_rounded, color: tema.colorScheme.error),
                const SizedBox(width: 10),
                Expanded(
                  child: Text(
                    'Ya no participas en esta sesión',
                    style: tema.textTheme.titleSmall?.copyWith(
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 6),
            Text(
              'La sesión terminó o tu acceso fue bloqueado. Vuelve al inicio para entrar a otra sesión con un código.',
              style: tema.textTheme.bodySmall?.copyWith(
                color: tema.colorScheme.onSurfaceVariant,
              ),
            ),
            const SizedBox(height: 12),
            FilledButton.tonalIcon(
              onPressed: onVolver,
              icon: const Icon(Icons.home_rounded),
              label: const Text('Volver al inicio'),
            ),
          ],
        ),
      ),
    );
  }
}

class _AvisoSesionCerrada extends StatelessWidget {
  const _AvisoSesionCerrada({required this.sesion});

  final SesionDetalle sesion;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Row(
          children: [
            Icon(Icons.nightlight_round, color: tema.colorScheme.secondary),
            const SizedBox(width: 12),
            Expanded(
              child: Text(
                sesion.finalizada
                    ? 'La sesión terminó. Gracias por participar.'
                    : 'La sesión está en pausa. Espera a que el DJ la reanude.',
                style: tema.textTheme.bodyMedium,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _SinPropuestas extends StatelessWidget {
  const _SinPropuestas({this.onProponer});

  final VoidCallback? onProponer;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          children: [
            Icon(Icons.music_off_rounded, size: 44, color: tema.colorScheme.primary),
            const SizedBox(height: 10),
            Text(
              'Todavía no hay propuestas',
              style: tema.textTheme.titleMedium?.copyWith(
                fontWeight: FontWeight.w700,
              ),
            ),
            const SizedBox(height: 4),
            Text(
              'Sé el primero en proponer una canción para esta sesión.',
              textAlign: TextAlign.center,
              style: tema.textTheme.bodySmall?.copyWith(
                color: tema.colorScheme.onSurfaceVariant,
              ),
            ),
            if (onProponer != null) ...[
              const SizedBox(height: 14),
              FilledButton.tonalIcon(
                onPressed: onProponer,
                icon: const Icon(Icons.add_rounded),
                label: const Text('Proponer canción'),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _Filtros extends StatelessWidget {
  const _Filtros({
    required this.seleccionado,
    required this.onCambiar,
    required this.total,
  });

  final int seleccionado;
  final ValueChanged<int> onCambiar;
  final int total;

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      scrollDirection: Axis.horizontal,
      child: Row(
        children: [
          _Filtro(
            texto: 'Todas ($total)',
            activo: seleccionado == 0,
            onTap: () => onCambiar(0),
          ),
          _Filtro(
            texto: 'Aprobadas',
            activo: seleccionado == 1,
            onTap: () => onCambiar(1),
          ),
          _Filtro(
            texto: 'En cola',
            activo: seleccionado == 2,
            onTap: () => onCambiar(2),
          ),
          _Filtro(
            texto: 'Pendientes',
            activo: seleccionado == 3,
            onTap: () => onCambiar(3),
          ),
        ],
      ),
    );
  }
}

class _Filtro extends StatelessWidget {
  const _Filtro({required this.texto, required this.activo, required this.onTap});

  final String texto;
  final bool activo;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(right: 8),
      child: ChoiceChip(
        label: Text(texto),
        selected: activo,
        onSelected: (_) => onTap(),
      ),
    );
  }
}
