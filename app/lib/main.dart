import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import 'config/theme.dart';
import 'core/api_client.dart';
import 'router/app_router.dart';
import 'services/app_services.dart';
import 'services/auth_service.dart';
import 'services/catalogo_service.dart';
import 'services/desempate_service.dart';
import 'services/propuesta_service.dart';
import 'services/sesion_service.dart';
import 'services/session_storage.dart';
import 'state/auth_state.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();

  final almacen = SessionStorage();
  final api = ApiClient(almacen: almacen);
  final auth = AuthState(
    servicio: AuthService(api),
    almacen: almacen,
    api: api,
  );
  final servicios = AppServices.crear(api);
  api.onNoAutorizado = auth.expirarSesion;

  runApp(ClubBeatApp(auth: auth, servicios: servicios));
  auth.inicializar();
}

class ClubBeatApp extends StatefulWidget {
  const ClubBeatApp({
    super.key,
    required this.auth,
    required this.servicios,
  });

  final AuthState auth;
  final AppServices servicios;

  @override
  State<ClubBeatApp> createState() => _ClubBeatAppState();
}

class _ClubBeatAppState extends State<ClubBeatApp> {
  late final GoRouter _router = crearRouter(widget.auth);

  @override
  Widget build(BuildContext context) {
    return MultiProvider(
      providers: [
        ChangeNotifierProvider<AuthState>.value(value: widget.auth),
        Provider<CatalogoService>.value(value: widget.servicios.catalogo),
        Provider<SesionService>.value(value: widget.servicios.sesiones),
        Provider<PropuestaService>.value(value: widget.servicios.propuestas),
        Provider<DesempateService>.value(value: widget.servicios.desempates),
      ],
      child: MaterialApp.router(
        title: 'ClubBeat',
        debugShowCheckedModeBanner: false,
        theme: AppTheme.claro(),
        darkTheme: AppTheme.oscuro(),
        themeMode: ThemeMode.dark,
        locale: const Locale('es'),
        supportedLocales: const [Locale('es'), Locale('en')],
        localizationsDelegates: GlobalMaterialLocalizations.delegates,
        routerConfig: _router,
      ),
    );
  }
}
