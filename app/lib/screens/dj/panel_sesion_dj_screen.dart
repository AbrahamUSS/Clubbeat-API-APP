import 'dart:async';

import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import '../../core/api_exception.dart';
import '../../models/desempate_models.dart';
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
import '../../widgets/chip_estado.dart';
import '../../widgets/dialogos.dart';
import '../../widgets/tarjeta_desempate.dart';
import '../../widgets/tarjeta_propuesta.dart';

/// Panel del DJ responsable: controla la sesión, modera propuestas, gestiona
/// la cola, bloquea participantes y resuelve el desempate.
class PanelSesionDjScreen extends StatefulWidget {
  const PanelSesionDjScreen({super.key, required this.idSesion});

  final int idSesion;

  @override
  State<PanelSesionDjScreen> createState() => _PanelSesionDjScreenState();
}

class _PanelSesionDjScreenState extends State<PanelSesionDjScreen> {
  late final SesionState _sesion;
  late final PropuestaState _propuestas;
  late final DesempateState _desempates;
  SesionRealtime? _realtime;
  StreamSubscription<EventoSesion>? _eventos;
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
    _sesion.cargarParticipantes();
    _propuestas.cargar(widget.idSesion);
    _propuestas.cargarHistorial();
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
        _sesion.cargarParticipantes(),
        _propuestas.refrescar(),
        _propuestas.cargarHistorial(),
        _desempates.refrescar(),
      ]);
    } finally {
      _refrescando = false;
    }
  }

  Future<void> _abrirSesion() async {
    try {
      final codigo = await context.read<SesionService>().abrir(widget.idSesion);
      if (!mounted) return;
      await mostrarCodigo(context, codigo, titulo: 'Sesión abierta');
      if (!mounted) return;
      await _refrescar();
    } on ApiException catch (excepcion) {
      if (!mounted) return;
      mostrarSnack(context, excepcion.mensaje, error: true);
    }
  }

  Future<void> _regenerarCodigo() async {
    try {
      final codigo =
          await context.read<SesionService>().regenerarCodigo(widget.idSesion);
      if (!mounted) return;
      await mostrarCodigo(context, codigo, titulo: 'Nuevo código de acceso');
      if (!mounted) return;
      await _refrescar();
    } on ApiException catch (excepcion) {
      if (!mounted) return;
      mostrarSnack(context, excepcion.mensaje, error: true);
    }
  }

  Future<void> _accionSesion(String accion) async {
    final servicio = context.read<SesionService>();
    try {
      switch (accion) {
        case 'pausar':
          await servicio.pausar(widget.idSesion);
        case 'reanudar':
          await servicio.reanudar(widget.idSesion);
        case 'cerrar':
          final confirmado = await confirmar(
            context,
            titulo: 'Cerrar la sesión',
            mensaje:
                'Se cerrarán la votación, la cola, el desempate y todas las participaciones. Esta acción no se puede deshacer.',
            etiqueta: 'Cerrar sesión',
            destructivo: true,
          );
          if (!confirmado || !mounted) return;
          await servicio.cerrar(widget.idSesion);
        case 'cancelar':
          final confirmado = await confirmar(
            context,
            titulo: 'Cancelar la sesión',
            mensaje: 'La sesión programada se cancelará y no podrá abrirse.',
            etiqueta: 'Cancelar sesión',
            destructivo: true,
          );
          if (!confirmado || !mounted) return;
          await servicio.cancelar(widget.idSesion);
      }
      if (!mounted) return;
      mostrarSnack(context, _mensajeAccion(accion));
      await _refrescar();
    } on ApiException catch (excepcion) {
      if (!mounted) return;
      mostrarSnack(context, excepcion.mensaje, error: true);
    }
  }

  Future<void> _decidir(int idPropuesta, String accion) async {
    final error = await _propuestas.decidir(idPropuesta, accion);
    if (!mounted) return;
    if (error != null) {
      mostrarSnack(context, error, error: true);
      return;
    }
    mostrarSnack(context, _mensajeDecision(accion));
  }

  Future<void> _decidirConMotivo(int idPropuesta, String accion) async {
    final motivo = await pedirMotivo(
      context,
      titulo: _tituloMotivo(accion),
      etiqueta: 'Guardar',
    );
    if (motivo == null || !mounted) return;
    final error = await _propuestas.decidir(
      idPropuesta,
      accion,
      motivo: motivo,
    );
    if (!mounted) return;
    if (error != null) {
      mostrarSnack(context, error, error: true);
      return;
    }
    mostrarSnack(context, _mensajeDecision(accion));
  }

  Future<void> _retirar(Propuesta propuesta) async {
    final confirmado = await confirmar(
      context,
      titulo: 'Retirar propuesta',
      mensaje:
          'Se retirará «${propuesta.titulo}» de la sesión. El historial conservará la decisión.',
      etiqueta: 'Retirar',
      destructivo: true,
    );
    if (!confirmado || !mounted) return;
    await _decidir(propuesta.idPropuesta, 'RETIRAR');
  }

  Future<void> _abrirDesempate() async {
    final error = await _desempates.abrir();
    if (!mounted) return;
    if (error != null) {
      mostrarSnack(context, error, error: true);
      return;
    }
    mostrarSnack(context, 'Ronda de desempate abierta durante 90 segundos.');
  }

  Future<void> _cerrarDesempate() async {
    final confirmado = await confirmar(
      context,
      titulo: 'Cerrar el desempate',
      mensaje:
          'Se cerrará la ronda y se calculará la propuesta ganadora. Si el empate persiste, ganará la más antigua.',
      etiqueta: 'Cerrar ronda',
    );
    if (!confirmado || !mounted) return;
    final resultados = await _desempates.cerrar();
    if (!mounted) return;
    final error = _desempates.error;
    if (error != null && resultados == null) {
      mostrarSnack(context, error, error: true);
      return;
    }
    DesempateResultado? ganadora;
    for (final resultado in resultados ?? const <DesempateResultado>[]) {
      if (resultado.ganadora) {
        ganadora = resultado;
        break;
      }
    }
    if (ganadora == null) {
      mostrarSnack(context, 'Ronda cerrada.');
    } else {
      mostrarSnack(
        context,
        'Ganadora: ${ganadora.titulo} — ${ganadora.artista} (${ganadora.votos} votos).',
      );
    }
  }

  Future<void> _mostrarParticipantes() async {
    await _sesion.cargarParticipantes();
    if (!mounted) return;
    await showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      backgroundColor: Theme.of(context).colorScheme.surface,
      builder: (context) => ChangeNotifierProvider<SesionState>.value(
        value: _sesion,
        child: Consumer<SesionState>(
          builder: (context, estado, _) {
            final activos = estado.participantes.where((p) => p.activo).toList();
            return SizedBox(
              height: MediaQuery.of(context).size.height * 0.72,
              child: Column(
                children: [
                  const SizedBox(height: 10),
                  Container(
                    width: 40,
                    height: 4,
                    decoration: BoxDecoration(
                      color: Theme.of(context).colorScheme.outlineVariant,
                      borderRadius: BorderRadius.circular(2),
                    ),
                  ),
                  Padding(
                    padding: const EdgeInsets.fromLTRB(20, 14, 12, 6),
                    child: Row(
                      children: [
                        Expanded(
                          child: Text(
                            'Participantes (${activos.length})',
                            style: Theme.of(context)
                                .textTheme
                                .titleLarge
                                ?.copyWith(fontWeight: FontWeight.w700),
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
                  Expanded(
                    child: estado.participantes.isEmpty
                        ? const Center(child: Text('Todavía no hay participantes.'))
                        : ListView.builder(
                            padding: const EdgeInsets.fromLTRB(12, 0, 12, 16),
                            itemCount: estado.participantes.length,
                            itemBuilder: (context, indice) {
                              final participante =
                                  estado.participantes[indice];
                              return ListTile(
                                leading: CircleAvatar(
                                  child: Text(_iniciales(participante.nombre)),
                                ),
                                title: Text(participante.nombre),
                                subtitle: Text(
                                  participante.activo
                                      ? 'Participando'
                                      : 'Retirado o bloqueado',
                                ),
                                trailing: participante.activo
                                    ? TextButton.icon(
                                        onPressed: () async {
                                          final confirmado = await confirmar(
                                            context,
                                            titulo: 'Bloquear participante',
                                            mensaje:
                                                '«${participante.nombre}» no podrá volver a ingresar a esta sesión.',
                                            etiqueta: 'Bloquear',
                                            destructivo: true,
                                          );
                                          if (!confirmado || !context.mounted) {
                                            return;
                                          }
                                          final error = await estado
                                              .bloquear(participante.idParticipacion);
                                          if (!context.mounted) return;
                                          if (error != null) {
                                            mostrarSnack(context, error,
                                                error: true);
                                          } else {
                                            mostrarSnack(
                                                context, 'Participante bloqueado.');
                                          }
                                        },
                                        icon: const Icon(Icons.block_rounded,
                                            size: 18),
                                        label: const Text('Bloquear'),
                                      )
                                    : const Icon(Icons.do_not_disturb_rounded),
                              );
                            },
                          ),
                  ),
                ],
              ),
            );
          },
        ),
      ),
    );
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
    final usuario = context.watch<AuthState>().usuario;

    return MultiProvider(
      providers: [
        ChangeNotifierProvider<SesionState>.value(value: _sesion),
        ChangeNotifierProvider<PropuestaState>.value(value: _propuestas),
        ChangeNotifierProvider<DesempateState>.value(value: _desempates),
      ],
      child: Consumer3<SesionState, PropuestaState, DesempateState>(
        builder: (context, sesionEstado, propuestasEstado, desempateEstado, _) {
          final sesion = sesionEstado.sesion;
          final esDj = sesion != null &&
              (usuario?.membresias.any(
                    (m) => m.esDj && m.idDiscoteca == sesion.idDiscoteca,
                  ) ??
                  false);
          final visibles = _filtrar(propuestasEstado.propuestas);

          return Scaffold(
            appBar: AppBar(
              title: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Panel de sesión',
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w500),
                  ),
                  Text(
                    sesion?.nombre ?? 'Cargando…',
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
                  onPressed: _refrescar,
                  icon: const Icon(Icons.refresh_rounded),
                ),
                const SizedBox(width: 4),
              ],
            ),
            body: RefreshIndicator(
              onRefresh: _refrescar,
              child: ListView(
                padding: const EdgeInsets.fromLTRB(16, 8, 16, 28),
                children: [
                  if (sesionEstado.error != null) ...[
                    _MensajeError(mensaje: sesionEstado.error!),
                    const SizedBox(height: 10),
                  ],
                  if (sesion == null)
                    const Padding(
                      padding: EdgeInsets.all(40),
                      child: Center(child: CircularProgressIndicator()),
                    )
                  else ...[
                    _CabeceraSesion(sesion: sesion),
                    const SizedBox(height: 12),
                    _AccionesSesion(
                      sesion: sesion,
                      esDj: esDj,
                      onAbrir: _abrirSesion,
                      onRegenerar: _regenerarCodigo,
                      onPausar: () => _accionSesion('pausar'),
                      onReanudar: () => _accionSesion('reanudar'),
                      onCerrar: () => _accionSesion('cerrar'),
                      onCancelar: () => _accionSesion('cancelar'),
                    ),
                    const SizedBox(height: 12),
                    _ResumenParticipantes(
                      sesion: sesion,
                      onGestionar: esDj ? _mostrarParticipantes : null,
                    ),
                    const SizedBox(height: 12),
                    TarjetaDesempate(
                      estado: desempateEstado,
                      esDj: esDj,
                      onAbrir: esDj ? _abrirDesempate : null,
                      onCerrar: esDj ? _cerrarDesempate : null,
                    ),
                    const SizedBox(height: 16),
                    Row(
                      children: [
                        Expanded(
                          child: Text(
                            'Propuestas',
                            style: Theme.of(context)
                                .textTheme
                                .titleMedium
                                ?.copyWith(fontWeight: FontWeight.w700),
                          ),
                        ),
                        Text(
                          '${propuestasEstado.propuestas.length} en total',
                          style:
                              Theme.of(context).textTheme.bodySmall?.copyWith(
                                    color: Theme.of(context)
                                        .colorScheme
                                        .onSurfaceVariant,
                                  ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 8),
                    _Filtros(
                      seleccionado: _filtro,
                      onCambiar: (valor) => setState(() => _filtro = valor),
                    ),
                    const SizedBox(height: 10),
                    if (propuestasEstado.cargando &&
                        propuestasEstado.propuestas.isEmpty)
                      const Padding(
                        padding: EdgeInsets.all(32),
                        child: Center(child: CircularProgressIndicator()),
                      )
                    else if (visibles.isEmpty)
                      const _SinPropuestas()
                    else
                      ...visibles.map(
                        (propuesta) => TarjetaPropuesta(
                          propuesta: propuesta,
                          mostrarPuesto: propuesta.totalVotos > 0,
                          acciones: esDj
                              ? _accionesPropuesta(propuesta)
                              : const [],
                        ),
                      ),
                    const SizedBox(height: 8),
                    _HistorialDecisiones(historial: propuestasEstado.historial),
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
      1 => propuestas.where((p) => p.pendiente || p.pospuesta).toList(growable: false),
      2 => propuestas.where((p) => p.aprobada).toList(growable: false),
      3 => propuestas.where((p) => p.enCola || p.sonando).toList(growable: false),
      _ => propuestas,
    };
  }

  List<Widget> _accionesPropuesta(Propuesta propuesta) {
    final acciones = <Widget>[];

    void agregar(
      String accion,
      String texto,
      IconData icono, {
      bool conMotivo = false,
      bool destructiva = false,
    }) {
      final estilo = destructiva
          ? OutlinedButton.styleFrom(
              foregroundColor: Theme.of(context).colorScheme.error,
            )
          : null;
      acciones.add(
        OutlinedButton.icon(
          onPressed: conMotivo
              ? () => _decidirConMotivo(propuesta.idPropuesta, accion)
              : () => _decidir(propuesta.idPropuesta, accion),
          style: estilo,
          icon: Icon(icono, size: 18),
          label: Text(texto),
        ),
      );
    }

    switch (propuesta.estado) {
      case 'PENDIENTE':
        agregar('APROBAR', 'Aprobar', Icons.check_circle_outline_rounded);
        agregar('POSPONER', 'Posponer', Icons.schedule_rounded,
            conMotivo: true);
        agregar('RECHAZAR', 'Rechazar', Icons.block_rounded,
            conMotivo: true, destructiva: true);
        acciones.add(
          OutlinedButton.icon(
            onPressed: () => _retirar(propuesta),
            style: OutlinedButton.styleFrom(
              foregroundColor: Theme.of(context).colorScheme.error,
            ),
            icon: const Icon(Icons.remove_circle_outline_rounded, size: 18),
            label: const Text('Retirar'),
          ),
        );
      case 'APROBADA':
        agregar('ENCOLAR', 'Encolar', Icons.queue_music_rounded);
        agregar('POSPONER', 'Posponer', Icons.schedule_rounded,
            conMotivo: true);
        agregar('RECHAZAR', 'Rechazar', Icons.block_rounded,
            conMotivo: true, destructiva: true);
        acciones.add(
          OutlinedButton.icon(
            onPressed: () => _retirar(propuesta),
            style: OutlinedButton.styleFrom(
              foregroundColor: Theme.of(context).colorScheme.error,
            ),
            icon: const Icon(Icons.remove_circle_outline_rounded, size: 18),
            label: const Text('Retirar'),
          ),
        );
      case 'POSPUESTA':
        agregar('APROBAR', 'Aprobar', Icons.check_circle_outline_rounded);
        agregar('RECHAZAR', 'Rechazar', Icons.block_rounded,
            conMotivo: true, destructiva: true);
        acciones.add(
          OutlinedButton.icon(
            onPressed: () => _retirar(propuesta),
            style: OutlinedButton.styleFrom(
              foregroundColor: Theme.of(context).colorScheme.error,
            ),
            icon: const Icon(Icons.remove_circle_outline_rounded, size: 18),
            label: const Text('Retirar'),
          ),
        );
      case 'EN_COLA':
        agregar('INICIAR', 'Iniciar', Icons.play_arrow_rounded);
        agregar('OMITIR', 'Omitir', Icons.skip_next_rounded,
            conMotivo: true);
        acciones.add(
          OutlinedButton.icon(
            onPressed: () => _retirar(propuesta),
            style: OutlinedButton.styleFrom(
              foregroundColor: Theme.of(context).colorScheme.error,
            ),
            icon: const Icon(Icons.remove_circle_outline_rounded, size: 18),
            label: const Text('Retirar'),
          ),
        );
      case 'REPRODUCIENDOSE':
        agregar('FINALIZAR', 'Finalizar', Icons.stop_circle_outlined);
        agregar('OMITIR', 'Omitir', Icons.skip_next_rounded,
            conMotivo: true);
    }

    return acciones;
  }

  static String _mensajeAccion(String accion) {
    return switch (accion) {
      'pausar' => 'Sesión pausada.',
      'reanudar' => 'Sesión reanudada.',
      'cerrar' => 'Sesión cerrada.',
      'cancelar' => 'Sesión cancelada.',
      _ => 'Sesión actualizada.',
    };
  }

  static String _mensajeDecision(String accion) {
    return switch (accion) {
      'APROBAR' => 'Propuesta aprobada.',
      'POSPONER' => 'Propuesta pospuesta.',
      'RECHAZAR' => 'Propuesta rechazada.',
      'ENCOLAR' => 'Propuesta agregada a la cola.',
      'INICIAR' => 'La canción está sonando.',
      'FINALIZAR' => 'Reproducción finalizada.',
      'OMITIR' => 'Canción omitida.',
      'RETIRAR' => 'Propuesta retirada.',
      _ => 'Propuesta actualizada.',
    };
  }

  static String _tituloMotivo(String accion) {
    return switch (accion) {
      'POSPONER' => 'Posponer propuesta',
      'RECHAZAR' => 'Rechazar propuesta',
      'OMITIR' => 'Omitir canción',
      _ => 'Motivo de la decisión',
    };
  }

  static String _iniciales(String nombre) {
    final partes = nombre.trim().split(RegExp(r'\s+'));
    if (partes.isEmpty || partes.first.isEmpty) return '?';
    if (partes.length == 1) return partes.first.substring(0, 1).toUpperCase();
    return (partes.first.substring(0, 1) + partes.last.substring(0, 1))
        .toUpperCase();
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
            tema.colorScheme.primary.withValues(alpha: 0.9),
            tema.colorScheme.secondary.withValues(alpha: 0.7),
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
            '${sesion.discoteca} · ${sesion.sala} · DJ: ${sesion.dj}',
            style: tema.textTheme.bodySmall?.copyWith(
              color: Colors.white.withValues(alpha: 0.88),
            ),
          ),
          if (sesion.expiracionCodigo != null && sesion.abierta) ...[
            const SizedBox(height: 6),
            Text(
              'Código vigente hasta ${_hora(sesion.expiracionCodigo!)}',
              style: tema.textTheme.bodySmall?.copyWith(
                color: Colors.white.withValues(alpha: 0.88),
              ),
            ),
          ],
          const SizedBox(height: 14),
          Wrap(
            spacing: 18,
            runSpacing: 8,
            children: [
              _Dato(
                icono: Icons.groups_rounded,
                valor: '${sesion.participantesActivos}',
                texto: 'asistentes',
              ),
              _Dato(
                icono: Icons.library_music_rounded,
                valor: '${sesion.propuestasAbiertas}',
                texto: 'propuestas',
              ),
              _Dato(
                icono: Icons.queue_music_rounded,
                valor: '${sesion.enCola}',
                texto: 'en cola',
              ),
            ],
          ),
        ],
      ),
    );
  }

  static String _hora(DateTime fecha) {
    final local = fecha.toLocal();
    return '${local.hour.toString().padLeft(2, '0')}:'
        '${local.minute.toString().padLeft(2, '0')}';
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
          style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w800),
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

class _AccionesSesion extends StatelessWidget {
  const _AccionesSesion({
    required this.sesion,
    required this.esDj,
    required this.onAbrir,
    required this.onRegenerar,
    required this.onPausar,
    required this.onReanudar,
    required this.onCerrar,
    required this.onCancelar,
  });

  final SesionDetalle sesion;
  final bool esDj;
  final VoidCallback onAbrir;
  final VoidCallback onRegenerar;
  final VoidCallback onPausar;
  final VoidCallback onReanudar;
  final VoidCallback onCerrar;
  final VoidCallback onCancelar;

  @override
  Widget build(BuildContext context) {
    if (!esDj) {
      return const Card(
        child: Padding(
          padding: EdgeInsets.all(14),
          child: Row(
            children: [
              Icon(Icons.visibility_rounded),
              SizedBox(width: 10),
              Expanded(
                child: Text(
                  'Estás viendo la sesión como administración. Solo el DJ responsable puede controlarla.',
                ),
              ),
            ],
          ),
        ),
      );
    }

    final botones = <Widget>[];
    switch (sesion.estado) {
      case 'PROGRAMADA':
        botones.add(
          FilledButton.icon(
            onPressed: onAbrir,
            icon: const Icon(Icons.play_arrow_rounded, size: 18),
            label: const Text('Abrir sesión'),
          ),
        );
        botones.add(
          OutlinedButton.icon(
            onPressed: onCancelar,
            icon: const Icon(Icons.cancel_outlined, size: 18),
            label: const Text('Cancelar'),
          ),
        );
      case 'ACTIVA':
        botones.add(
          FilledButton.tonalIcon(
            onPressed: onPausar,
            icon: const Icon(Icons.pause_rounded, size: 18),
            label: const Text('Pausar'),
          ),
        );
        botones.add(
          OutlinedButton.icon(
            onPressed: onRegenerar,
            icon: const Icon(Icons.key_rounded, size: 18),
            label: const Text('Nuevo código'),
          ),
        );
        botones.add(
          OutlinedButton.icon(
            onPressed: onCerrar,
            icon: const Icon(Icons.stop_circle_outlined, size: 18),
            label: const Text('Cerrar sesión'),
          ),
        );
      case 'PAUSADA':
        botones.add(
          FilledButton.icon(
            onPressed: onReanudar,
            icon: const Icon(Icons.play_arrow_rounded, size: 18),
            label: const Text('Reanudar'),
          ),
        );
        botones.add(
          OutlinedButton.icon(
            onPressed: onRegenerar,
            icon: const Icon(Icons.key_rounded, size: 18),
            label: const Text('Nuevo código'),
          ),
        );
        botones.add(
          OutlinedButton.icon(
            onPressed: onCerrar,
            icon: const Icon(Icons.stop_circle_outlined, size: 18),
            label: const Text('Cerrar sesión'),
          ),
        );
    }

    if (botones.isEmpty) return const SizedBox.shrink();
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Wrap(spacing: 8, runSpacing: 8, children: botones),
      ),
    );
  }
}

class _ResumenParticipantes extends StatelessWidget {
  const _ResumenParticipantes({required this.sesion, this.onGestionar});

  final SesionDetalle sesion;
  final VoidCallback? onGestionar;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Card(
      child: ListTile(
        contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
        leading: CircleAvatar(
          backgroundColor: tema.colorScheme.tertiaryContainer,
          child: Icon(
            Icons.groups_rounded,
            color: tema.colorScheme.onTertiaryContainer,
          ),
        ),
        title: Text(
          '${sesion.participantesActivos} asistentes activos',
          style: const TextStyle(fontWeight: FontWeight.w700),
        ),
        subtitle: const Text('Gestiona el acceso y bloquea participantes.'),
        trailing: onGestionar == null
            ? null
            : TextButton(
                onPressed: onGestionar,
                child: const Text('Gestionar'),
              ),
      ),
    );
  }
}

class _Filtros extends StatelessWidget {
  const _Filtros({required this.seleccionado, required this.onCambiar});

  final int seleccionado;
  final ValueChanged<int> onCambiar;

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      scrollDirection: Axis.horizontal,
      child: Row(
        children: [
          _Filtro(
            texto: 'Todas',
            activo: seleccionado == 0,
            onTap: () => onCambiar(0),
          ),
          _Filtro(
            texto: 'Pendientes',
            activo: seleccionado == 1,
            onTap: () => onCambiar(1),
          ),
          _Filtro(
            texto: 'Aprobadas',
            activo: seleccionado == 2,
            onTap: () => onCambiar(2),
          ),
          _Filtro(
            texto: 'Cola',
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

class _SinPropuestas extends StatelessWidget {
  const _SinPropuestas();

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          children: [
            Icon(
              Icons.music_note_rounded,
              size: 42,
              color: Theme.of(context).colorScheme.primary,
            ),
            const SizedBox(height: 10),
            Text(
              'No hay propuestas en este filtro',
              style: Theme.of(context).textTheme.titleMedium?.copyWith(
                    fontWeight: FontWeight.w700,
                  ),
            ),
            const SizedBox(height: 4),
            Text(
              'Cuando los asistentes propongan canciones aparecerán aquí para moderarlas.',
              textAlign: TextAlign.center,
              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: Theme.of(context).colorScheme.onSurfaceVariant,
                  ),
            ),
          ],
        ),
      ),
    );
  }
}

class _HistorialDecisiones extends StatelessWidget {
  const _HistorialDecisiones({required this.historial});

  final List<DecisionHistorial> historial;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    if (historial.isEmpty) return const SizedBox.shrink();

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Icon(Icons.history_rounded, color: tema.colorScheme.secondary),
                const SizedBox(width: 8),
                Text(
                  'Últimas decisiones',
                  style: tema.textTheme.titleSmall?.copyWith(
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 8),
            ...historial.take(6).map(
                  (decision) => Padding(
                    padding: const EdgeInsets.only(bottom: 6),
                    child: Row(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Icon(
                          _icono(decision.accion),
                          size: 16,
                          color: tema.colorScheme.onSurfaceVariant,
                        ),
                        const SizedBox(width: 8),
                        Expanded(
                          child: Text(
                            '${decision.titulo} · ${decision.accion}',
                            style: tema.textTheme.bodySmall,
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
          ],
        ),
      ),
    );
  }

  static IconData _icono(String accion) {
    return switch (accion) {
      'APROBAR' => Icons.check_circle_outline_rounded,
      'RECHAZAR' => Icons.block_rounded,
      'POSPONER' => Icons.schedule_rounded,
      'ENCOLAR' => Icons.queue_music_rounded,
      'INICIAR' => Icons.play_arrow_rounded,
      'FINALIZAR' => Icons.stop_circle_outlined,
      'OMITIR' => Icons.skip_next_rounded,
      'RETIRAR' => Icons.remove_circle_outline_rounded,
      _ => Icons.history_rounded,
    };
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
